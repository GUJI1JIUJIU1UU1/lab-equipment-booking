package com.lab.share.auth.equipment;

import com.lab.share.auth.equipment.EquipmentDtos.*;
import com.lab.share.auth.exception.ApiException;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.*;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EquipmentService {
  private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");
  private final JdbcTemplate jdbc;
  private final Clock clock;
  private final RowMapper<Equipment> mapper = (rs, row) -> new Equipment(
      rs.getLong("equipment_id"), rs.getString("code"), rs.getString("name"),
      rs.getString("location"), rs.getString("description"), Status.valueOf(rs.getString("status")));

  public EquipmentService(JdbcTemplate jdbc, Clock clock) { this.jdbc=jdbc; this.clock=clock; }

  @Transactional(readOnly=true)
  public List<Equipment> list(String q, String status) {
    if (status != null && !status.isEmpty() && !Set.of("AVAILABLE", "MAINTENANCE").contains(status))
      throw new ApiException(400, "设备状态不合法");
    // LOCATE treats SQL wildcard characters as literal name characters.
    return jdbc.query("SELECT * FROM lab_equipment WHERE LOCATE(LOWER(?), LOWER(name)) > 0 "
        + "AND (? = '' OR status = ?) ORDER BY equipment_id", mapper,
        q == null ? "" : q.trim(), status == null ? "" : status, status == null ? "" : status);
  }

  @Transactional(readOnly=true)
  public Equipment detail(long id) { return find(id, false); }

  private Equipment find(long id, boolean lock) {
    var rows=jdbc.query("SELECT * FROM lab_equipment WHERE equipment_id=?" + (lock ? " FOR UPDATE" : ""), mapper, id);
    if (rows.isEmpty()) throw new ApiException(404, "设备不存在");
    return rows.get(0);
  }

  @Transactional
  public Equipment create(CreateInput input) {
    var key = new GeneratedKeyHolder();
    try {
      jdbc.update(connection -> {
        var statement=connection.prepareStatement(
            "INSERT INTO lab_equipment(code,name,location,description,status) VALUES (?,?,?,?,'AVAILABLE')",
            Statement.RETURN_GENERATED_KEYS);
        statement.setString(1,input.code().trim()); statement.setString(2,input.name().trim());
        statement.setString(3,input.location().trim()); statement.setString(4,description(input.description()));
        return statement;
      },key);
    } catch (DuplicateKeyException e) {
      throw new ApiException(409, "设备编号已存在");
    }
    return find(Objects.requireNonNull(key.getKey()).longValue(),false);
  }

  @Transactional
  public Equipment edit(long id, EditInput input) {
    find(id,true);
    jdbc.update("UPDATE lab_equipment SET name=?,location=?,description=? WHERE equipment_id=?",
        input.name().trim(),input.location().trim(),description(input.description()),id);
    return find(id,false);
  }

  @Transactional
  public Equipment status(long id, Status status) {
    // Shared B/C/D protocol: transaction -> equipment row lock -> related
    // reservation locks (if needed) -> validate -> write. B changes no reservation.
    find(id,true);
    jdbc.update("UPDATE lab_equipment SET status=? WHERE equipment_id=?",status.name(),id);
    return find(id,false);
  }

  @Transactional(readOnly=true)
  public Availability availability(long id, LocalDate date) {
    Equipment equipment=find(id,false);
    Instant now=clock.instant();
    LocalDate today=now.atZone(SHANGHAI).toLocalDate();
    if (date.isBefore(today) || date.isAfter(today.plusDays(6)))
      throw new ApiException(400,"日期必须为上海当天至第6天");
    Instant first=date.atTime(8,0).atZone(SHANGHAI).toInstant();
    Instant end=first.plusSeconds(24*1800);
    // Effective C occupation: PENDING expires exactly at start; APPROVED stays
    // occupied. No applicant data is selected or returned, no C writes here.
    Set<Instant> occupied=new HashSet<>(jdbc.query(
        "SELECT slot_start FROM lab_reservation WHERE equipment_id=? AND slot_start>=? AND slot_start<? "
        + "AND (status='APPROVED' OR (status='PENDING' AND slot_start>?))",
        (rs,row)->rs.getTimestamp(1, Calendar.getInstance(TimeZone.getTimeZone("UTC"))).toInstant(),
        id, timestamp(first), timestamp(end), timestamp(now)));
    var slots=new ArrayList<Slot>(24);
    for (int i=0;i<24;i++) {
      Instant start=first.plusSeconds(i*1800L);
      String state=equipment.status()==Status.MAINTENANCE ? "MAINTENANCE"
          : occupied.contains(start) ? "OCCUPIED" : !start.isAfter(now) ? "PAST" : "FREE";
      slots.add(new Slot(start,start.plusSeconds(1800),state));
    }
    return new Availability(id,date,SHANGHAI.getId(),now,List.copyOf(slots));
  }

  // Bind UTC wall times independently of the host JVM timezone.
  private LocalDateTime timestamp(Instant time) { return LocalDateTime.ofInstant(time, ZoneOffset.UTC); }
  private String description(String value) { return value==null ? "" : value; }
}
