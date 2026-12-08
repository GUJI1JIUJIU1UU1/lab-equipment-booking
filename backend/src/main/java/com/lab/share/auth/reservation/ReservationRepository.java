package com.lab.share.auth.reservation;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Calendar;
import java.util.List;
import java.util.Optional;
import java.util.TimeZone;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ReservationRepository {
  private static final String RESERVATION_SELECT =
      "SELECT r.reservation_id,r.user_id,r.equipment_id,e.name AS equipment_name,"
          + "u.nick_name AS applicant_name,r.slot_start,r.slot_end,r.purpose,r.status,"
          + "r.review_reason "
          + "FROM lab_reservation r "
          + "JOIN lab_equipment e ON e.equipment_id=r.equipment_id "
          + "JOIN sys_user u ON u.user_id=r.user_id ";

  private final JdbcTemplate jdbc;

  public record EquipmentRow(long equipmentId, String name, String status) {}

  public record ReservationRow(
      long reservationId,
      long userId,
      long equipmentId,
      String equipmentName,
      String applicantName,
      Instant slotStart,
      Instant slotEnd,
      String purpose,
      String status,
      String reviewReason) {}

  public record ExpirationCandidate(long reservationId, long equipmentId) {}

  public record ExpirationRow(
      long reservationId, long equipmentId, String status, Instant slotStart) {}

  public record CancellationRow(
      long reservationId, long userId, long equipmentId, String status, Instant slotStart) {}

  public record ReviewRow(
      long reservationId, long equipmentId, String status, Instant slotStart) {}

  public ReservationRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public Optional<EquipmentRow> lockEquipment(long equipmentId) {
    List<EquipmentRow> rows =
        jdbc.query(
            "SELECT equipment_id,name,status FROM lab_equipment WHERE equipment_id=? FOR UPDATE",
            (rs, row) ->
                new EquipmentRow(
                    rs.getLong("equipment_id"),
                    rs.getString("name"),
                    rs.getString("status")),
            equipmentId);
    return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
  }

  public boolean lockActiveSlot(long equipmentId, Instant slotStart) {
    List<Long> rows =
        jdbc.query(
            "SELECT reservation_id FROM lab_reservation "
                + "WHERE equipment_id=? AND slot_start=? "
                + "AND status IN ('PENDING','APPROVED') FOR UPDATE",
            ps -> {
              ps.setLong(1, equipmentId);
              ps.setTimestamp(2, utcTimestamp(slotStart), utcCalendar());
            },
            (rs, row) -> rs.getLong("reservation_id"));
    return !rows.isEmpty();
  }

  public long insert(long userId, long equipmentId, Instant slotStart, Instant slotEnd,
      String purpose) {
    jdbc.update(
        connection -> {
          PreparedStatement statement =
              connection.prepareStatement(
                  "INSERT INTO lab_reservation"
                      + "(user_id,equipment_id,slot_start,slot_end,purpose,status)"
                      + " VALUES (?,?,?,?,?,'PENDING')");
          statement.setLong(1, userId);
          statement.setLong(2, equipmentId);
          statement.setTimestamp(3, utcTimestamp(slotStart), utcCalendar());
          statement.setTimestamp(4, utcTimestamp(slotEnd), utcCalendar());
          statement.setString(5, purpose);
          return statement;
        });
    List<Long> rows =
        jdbc.query(
            "SELECT reservation_id FROM lab_reservation "
                + "WHERE user_id=? AND equipment_id=? AND slot_start=? "
                + "AND status='PENDING'",
            ps -> {
              ps.setLong(1, userId);
              ps.setLong(2, equipmentId);
              ps.setTimestamp(3, utcTimestamp(slotStart), utcCalendar());
            },
            (rs, row) -> rs.getLong("reservation_id"));
    if (rows.isEmpty()) {
      throw new IllegalStateException("预约插入后无法读取 reservation_id");
    }
    return rows.get(0);
  }

  public List<ReservationRow> findAllByUserId(long userId) {
    return jdbc.query(
        RESERVATION_SELECT
            + "WHERE r.user_id=? ORDER BY r.slot_start DESC,r.reservation_id DESC",
        ReservationRepository::mapReservation,
        userId);
  }

  public Optional<ReservationRow> findById(long reservationId) {
    List<ReservationRow> rows =
        jdbc.query(
            RESERVATION_SELECT + "WHERE r.reservation_id=?",
            ReservationRepository::mapReservation,
            reservationId);
    return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
  }

  public List<ExpirationCandidate> findDuePending(Instant now, int limit) {
    return jdbc.query(
        "SELECT reservation_id,equipment_id FROM lab_reservation "
            + "WHERE status='PENDING' AND slot_start<=? "
            + "ORDER BY equipment_id ASC,reservation_id ASC LIMIT ?",
        ps -> {
          ps.setTimestamp(1, utcTimestamp(now), utcCalendar());
          ps.setInt(2, limit);
        },
        (rs, row) ->
            new ExpirationCandidate(
                rs.getLong("reservation_id"), rs.getLong("equipment_id")));
  }

  public List<ExpirationCandidate> findDuePendingByUserId(
      long userId, Instant now, int limit) {
    return jdbc.query(
        "SELECT reservation_id,equipment_id FROM lab_reservation "
            + "WHERE user_id=? AND status='PENDING' AND slot_start<=? "
            + "ORDER BY equipment_id ASC,reservation_id ASC LIMIT ?",
        ps -> {
          ps.setLong(1, userId);
          ps.setTimestamp(2, utcTimestamp(now), utcCalendar());
          ps.setInt(3, limit);
        },
        (rs, row) ->
            new ExpirationCandidate(
                rs.getLong("reservation_id"), rs.getLong("equipment_id")));
  }

  public Optional<ExpirationRow> lockExpirationById(long reservationId) {
    return queryExpiration(" FOR UPDATE", reservationId);
  }

  public Optional<ExpirationRow> findExpirationById(long reservationId) {
    return queryExpiration("", reservationId);
  }

  public Optional<CancellationRow> lockCancellationById(long reservationId) {
    return queryCancellation(" FOR UPDATE", reservationId);
  }

  public Optional<CancellationRow> findCancellationById(long reservationId) {
    return queryCancellation("", reservationId);
  }

  public Optional<ReviewRow> lockReviewById(long reservationId) {
    return queryReview(" FOR UPDATE", reservationId);
  }

  public Optional<ReviewRow> findReviewById(long reservationId) {
    return queryReview("", reservationId);
  }

  public int cancel(long reservationId, String expectedStatus, Instant now) {
    return jdbc.update(
        "UPDATE lab_reservation SET status='CANCELLED',cancelled_at=? "
            + "WHERE reservation_id=? AND status=? AND slot_start>?",
        ps -> {
          ps.setTimestamp(1, utcTimestamp(now), utcCalendar());
          ps.setLong(2, reservationId);
          ps.setString(3, expectedStatus);
          ps.setTimestamp(4, utcTimestamp(now), utcCalendar());
        });
  }

  public int expirePending(long reservationId, Instant now) {
    return jdbc.update(
        "UPDATE lab_reservation SET status='EXPIRED' "
            + "WHERE reservation_id=? AND status='PENDING' AND slot_start<=?",
        ps -> {
          ps.setLong(1, reservationId);
          ps.setTimestamp(2, utcTimestamp(now), utcCalendar());
        });
  }

  public int approve(long reservationId, long reviewerId, Instant now) {
    return jdbc.update(
        "UPDATE lab_reservation SET status='APPROVED',reviewed_by=?,reviewed_at=? "
            + "WHERE reservation_id=? AND status='PENDING' AND slot_start>?",
        ps -> {
          ps.setLong(1, reviewerId);
          ps.setTimestamp(2, utcTimestamp(now), utcCalendar());
          ps.setLong(3, reservationId);
          ps.setTimestamp(4, utcTimestamp(now), utcCalendar());
        });
  }

  public int reject(long reservationId, String reason, long reviewerId, Instant now) {
    return jdbc.update(
        "UPDATE lab_reservation SET status='REJECTED',review_reason=?,"
            + "reviewed_by=?,reviewed_at=? "
            + "WHERE reservation_id=? AND status='PENDING' AND slot_start>?",
        ps -> {
          ps.setString(1, reason);
          ps.setLong(2, reviewerId);
          ps.setTimestamp(3, utcTimestamp(now), utcCalendar());
          ps.setLong(4, reservationId);
          ps.setTimestamp(5, utcTimestamp(now), utcCalendar());
        });
  }

  public List<ReservationRow> findPending(Instant now) {
    return jdbc.query(
        RESERVATION_SELECT
            + "WHERE r.status='PENDING' AND r.slot_start>? "
            + "ORDER BY r.slot_start ASC,r.reservation_id ASC",
        ps -> ps.setTimestamp(1, utcTimestamp(now), utcCalendar()),
        ReservationRepository::mapReservation);
  }

  public List<ReservationRow> findAll(String status) {
    if (status == null || status.isEmpty()) {
      return jdbc.query(
          RESERVATION_SELECT + "ORDER BY r.slot_start DESC,r.reservation_id DESC",
          ReservationRepository::mapReservation);
    }
    return jdbc.query(
        RESERVATION_SELECT
            + "WHERE r.status=? ORDER BY r.slot_start DESC,r.reservation_id DESC",
        ReservationRepository::mapReservation,
        status);
  }

  private Optional<CancellationRow> queryCancellation(String suffix, long reservationId) {
    List<CancellationRow> rows =
        jdbc.query(
            "SELECT reservation_id,user_id,equipment_id,status,slot_start FROM lab_reservation "
                + "WHERE reservation_id=?"
                + suffix,
            ReservationRepository::mapCancellation,
            reservationId);
    return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
  }

  private Optional<ExpirationRow> queryExpiration(String suffix, long reservationId) {
    List<ExpirationRow> rows =
        jdbc.query(
            "SELECT reservation_id,equipment_id,status,slot_start FROM lab_reservation "
                + "WHERE reservation_id=?"
                + suffix,
            ReservationRepository::mapExpiration,
            reservationId);
    return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
  }

  private Optional<ReviewRow> queryReview(String suffix, long reservationId) {
    List<ReviewRow> rows =
        jdbc.query(
            "SELECT reservation_id,equipment_id,status,slot_start FROM lab_reservation "
                + "WHERE reservation_id=?"
                + suffix,
            (rs, row) ->
                new ReviewRow(
                    rs.getLong("reservation_id"),
                    rs.getLong("equipment_id"),
                    rs.getString("status"),
                    rs.getTimestamp("slot_start", utcCalendar()).toInstant()),
            reservationId);
    return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
  }

  private static CancellationRow mapCancellation(java.sql.ResultSet rs, int rowNum)
      throws java.sql.SQLException {
    return new CancellationRow(
        rs.getLong("reservation_id"),
        rs.getLong("user_id"),
        rs.getLong("equipment_id"),
        rs.getString("status"),
        rs.getTimestamp("slot_start", utcCalendar()).toInstant());
  }

  private static ExpirationRow mapExpiration(java.sql.ResultSet rs, int rowNum)
      throws java.sql.SQLException {
    return new ExpirationRow(
        rs.getLong("reservation_id"),
        rs.getLong("equipment_id"),
        rs.getString("status"),
        rs.getTimestamp("slot_start", utcCalendar()).toInstant());
  }

  private static ReservationRow mapReservation(java.sql.ResultSet rs, int rowNum)
      throws java.sql.SQLException {
    return new ReservationRow(
        rs.getLong("reservation_id"),
        rs.getLong("user_id"),
        rs.getLong("equipment_id"),
        rs.getString("equipment_name"),
        rs.getString("applicant_name"),
        rs.getTimestamp("slot_start", utcCalendar()).toInstant(),
        rs.getTimestamp("slot_end", utcCalendar()).toInstant(),
        rs.getString("purpose"),
        rs.getString("status"),
        rs.getString("review_reason"));
  }

  private static Timestamp utcTimestamp(Instant instant) {
    return Timestamp.from(instant);
  }

  private static Calendar utcCalendar() {
    return Calendar.getInstance(TimeZone.getTimeZone("UTC"));
  }
}
