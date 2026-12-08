package com.lab.share.auth.usage;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import com.lab.share.auth.usage.UsageQueryDtos.*;

@Repository
public class UsageQueryRepository {
  private final JdbcTemplate jdbc;
  public UsageQueryRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
  private static final String JOIN = " FROM lab_usage u JOIN lab_reservation r ON r.reservation_id=u.reservation_id"
      + " JOIN lab_equipment e ON e.equipment_id=r.equipment_id JOIN sys_user s ON s.user_id=r.user_id";
  private record Query(String sql, List<Object> args) {}
  private Query where(Filter f) {
    StringBuilder sql = new StringBuilder(JOIN + " WHERE 1=1");
    List<Object> args = new ArrayList<>();
    if (f.userId()!=null) { sql.append(" AND r.user_id=?"); args.add(f.userId()); }
    if (f.equipmentId()!=null) { sql.append(" AND r.equipment_id=?"); args.add(f.equipmentId()); }
    if (f.status()!=null) { sql.append(" AND u.status=?"); args.add(f.status()); }
    if (f.from()!=null) { sql.append(" AND r.slot_start>=? AND r.slot_start<?"); args.add(f.from()); args.add(f.until()); }
    return new Query(sql.toString(), args);
  }
  private void bind(PreparedStatement ps, List<Object> args) throws SQLException {
    for (int i=0; i<args.size(); i++) {
      Object value=args.get(i);
      if (value instanceof Instant instant) ps.setTimestamp(i+1, Timestamp.from(instant), UsageRepository.utc());
      else ps.setObject(i+1, value);
    }
  }
  public List<Row> rows(Filter f, boolean paged) {
    Query q=where(f);
    String sql="SELECT u.usage_id,e.name AS equipment_name,s.nick_name AS applicant_name,u.actual_start,u.actual_end,u.duration_seconds,u.status"
        + q.sql() + " ORDER BY u.actual_start DESC,u.usage_id DESC";
    if (paged) { sql += " LIMIT ? OFFSET ?"; q.args().add(f.pageSize()); q.args().add(((long)f.pageNum()-1)*f.pageSize()); }
    return jdbc.query(sql, ps -> bind(ps,q.args()), (rs,n) -> {
      Timestamp end=rs.getTimestamp("actual_end",UsageRepository.utc());
      return new Row(rs.getLong("usage_id"),rs.getString("equipment_name"),rs.getString("applicant_name"),
          rs.getTimestamp("actual_start",UsageRepository.utc()).toInstant(),end==null?null:end.toInstant(),
          rs.getObject("duration_seconds",Long.class),rs.getString("status"));
    });
  }
  public long count(Filter f) {
    Query q=where(f);
    return jdbc.query("SELECT COUNT(*)"+q.sql(),ps -> bind(ps,q.args()),rs -> {rs.next();return rs.getLong(1);});
  }
}
