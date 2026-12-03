package com.lab.share.auth.statistics;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import com.lab.share.auth.statistics.StatisticsDtos.*;

@Repository
public class StatisticsRepository {
  private final JdbcTemplate jdbc;
  public StatisticsRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

  // lab_usage has one row per reservation. Only completed usage contributes duration.
  private static final String COUNTS = """
      COUNT(*) AS reservation_count,
      SUM(CASE WHEN r.status='APPROVED' THEN 1 ELSE 0 END) AS approved_count,
      SUM(CASE WHEN u.status='COMPLETED' THEN 1 ELSE 0 END) AS completed_count,
      COALESCE(SUM(CASE WHEN u.status='COMPLETED' THEN u.duration_seconds ELSE 0 END),0) AS duration_seconds
      """;
  private static final String FROM = """
      FROM lab_reservation r
      LEFT JOIN lab_usage u ON u.reservation_id=r.reservation_id
      """;

  public Summary summary() {
    return jdbc.queryForObject("SELECT " + COUNTS + FROM, (rs,n) ->
        new Summary(rs.getLong("reservation_count"), rs.getLong("approved_count"),
            rs.getLong("completed_count"), rs.getLong("duration_seconds")));
  }

  public List<Equipment> equipment(Instant from, Instant until) {
    return jdbc.query("SELECT r.equipment_id,e.name AS equipment_name," + COUNTS + FROM
        + " JOIN lab_equipment e ON e.equipment_id=r.equipment_id"
        + " WHERE r.slot_start>=? AND r.slot_start<?"
        + " GROUP BY r.equipment_id,e.name ORDER BY r.equipment_id",
        ps -> {
          var utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
          ps.setTimestamp(1, Timestamp.from(from), utc);
          ps.setTimestamp(2, Timestamp.from(until), utc);
        },
        (rs,n) -> new Equipment(rs.getLong("equipment_id"),rs.getString("equipment_name"),
            rs.getLong("reservation_count"),rs.getLong("approved_count"),
            rs.getLong("completed_count"),rs.getLong("duration_seconds")));
  }
}

