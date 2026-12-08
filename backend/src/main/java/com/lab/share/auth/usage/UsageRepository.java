package com.lab.share.auth.usage;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import com.lab.share.auth.exception.ApiException;
import com.lab.share.auth.usage.UsageDtos.Detail;

@Repository
public class UsageRepository {
  private final JdbcTemplate jdbc;
  public UsageRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
  public record Booking(long id, long userId, long equipmentId, String status,
      Instant start, Instant end) {}
  static Calendar utc() { return Calendar.getInstance(TimeZone.getTimeZone("UTC")); }

  public Booking booking(long id, boolean lock) {
    var rows = jdbc.query("SELECT * FROM lab_reservation WHERE reservation_id=?" + (lock ? " FOR UPDATE" : ""),
        (rs, n) -> new Booking(rs.getLong("reservation_id"), rs.getLong("user_id"),
            rs.getLong("equipment_id"), rs.getString("status"),
            rs.getTimestamp("slot_start", utc()).toInstant(), rs.getTimestamp("slot_end", utc()).toInstant()), id);
    if (rows.isEmpty()) throw new ApiException(404, "预约或使用记录不存在");
    return rows.get(0);
  }
  public String lockEquipment(long id) {
    var rows = jdbc.query("SELECT status FROM lab_equipment WHERE equipment_id=? FOR UPDATE",
        (rs, n) -> rs.getString(1), id);
    if (rows.isEmpty()) throw new ApiException(404, "预约或使用记录不存在");
    return rows.get(0);
  }
  public long reservationForUsage(long id) {
    var rows = jdbc.query("SELECT reservation_id FROM lab_usage WHERE usage_id=?", (rs,n) -> rs.getLong(1), id);
    if (rows.isEmpty()) throw new ApiException(404, "预约或使用记录不存在");
    return rows.get(0);
  }
  public Detail detail(long reservationId, boolean lock) {
    List<Detail> rows = jdbc.query("SELECT * FROM lab_usage WHERE reservation_id=?" + (lock ? " FOR UPDATE" : ""),
        (rs, n) -> {
          Timestamp end = rs.getTimestamp("actual_end", utc());
          return new Detail(rs.getLong("usage_id"), rs.getLong("reservation_id"),
              rs.getTimestamp("actual_start", utc()).toInstant(), end == null ? null : end.toInstant(),
              rs.getObject("duration_seconds", Long.class), rs.getString("status"), rs.getString("notes"));
        }, reservationId);
    return rows.isEmpty() ? null : rows.get(0);
  }
  public void insert(long reservationId, Instant now) {
    jdbc.update("INSERT INTO lab_usage(reservation_id,actual_start,status,notes) VALUES (?,?,'IN_USE','')",
        ps -> { ps.setLong(1,reservationId); ps.setTimestamp(2,Timestamp.from(now),utc()); });
  }
  public void finish(long id, Instant end, long seconds, String notes) {
    int changed = jdbc.update("UPDATE lab_usage SET actual_end=?,duration_seconds=?,notes=?,status='COMPLETED' WHERE usage_id=? AND status='IN_USE'",
        ps -> { ps.setTimestamp(1,Timestamp.from(end),utc()); ps.setLong(2,seconds); ps.setString(3,notes); ps.setLong(4,id); });
    if (changed != 1) throw new IllegalStateException("使用登记请求不符合条件");
  }
}
