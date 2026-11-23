package com.lab.share.auth.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lab.share.auth.entity.User;
import com.lab.share.auth.repository.UserRepository;
import com.lab.share.auth.security.TokenService;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReservationAdminQueryIntegrationTest {
  @TestConfiguration
  static class TimeConfig {
    @Bean
    @Primary
    Clock adminQueryClock() {
      return Clock.fixed(Instant.parse("2030-05-01T01:00:00Z"), ZoneOffset.UTC);
    }
  }

  private static final String USER = "admin_query_user";
  private static final String ADMIN = "admin_query_admin";
  private static final String OTHER = "admin_query_other";
  private static final List<String> USER_NAMES = List.of(USER, ADMIN, OTHER);
  private static final List<String> EQUIPMENT_CODES =
      List.of("Q001", "Q002", "Q003", "Q004");

  @Autowired MockMvc mvc;
  @Autowired JdbcTemplate jdbc;
  @Autowired UserRepository users;
  @Autowired TokenService tokens;

  private String userToken;
  private String adminToken;
  private long equipmentId;

  @BeforeEach
  void setup() {
    cleanupSyntheticData();
    userToken = "Bearer " + tokens.issue(createUser(USER, "总览用户", "user"));
    adminToken = "Bearer " + tokens.issue(createUser(ADMIN, "总览管理员", "admin"));
    createUser(OTHER, "其他用户", "user");
    equipmentId = createEquipment("Q001");
  }

  @AfterEach
  void cleanup() {
    cleanupSyntheticData();
  }

  private User createUser(String userName, String nickName, String role) {
    User user = new User();
    user.setUserName(userName);
    user.setNickName(nickName);
    user.setRole(role);
    user.setPassword("unused-test-hash");
    return users.saveAndFlush(user);
  }

  private void cleanupSyntheticData() {
    jdbc.update(
        "DELETE FROM lab_reservation WHERE equipment_id IN "
            + "(SELECT equipment_id FROM lab_equipment WHERE code IN "
            + "('Q001','Q002','Q003','Q004'))");
    jdbc.update(
        "DELETE FROM lab_equipment WHERE code IN ('Q001','Q002','Q003','Q004')");
    jdbc.update(
        "DELETE FROM auth_session WHERE user_id IN "
            + "(SELECT user_id FROM sys_user WHERE user_name IN "
            + "('admin_query_user','admin_query_admin','admin_query_other'))");
    jdbc.update(
        "DELETE FROM sys_user WHERE user_name IN "
            + "('admin_query_user','admin_query_admin','admin_query_other')");
  }

  private long createEquipment(String code) {
    jdbc.update(
        "INSERT INTO lab_equipment(code,name,location,description,status) VALUES (?,?,?,?,?)",
        code,
        "显微镜",
        "A101",
        "测试设备",
        "AVAILABLE");
    return jdbc.queryForObject(
        "SELECT equipment_id FROM lab_equipment WHERE code=?", Long.class, code);
  }

  private long insertReservation(
      String userName,
      long equipment,
      String slotStart,
      String purpose,
      String status,
      String reviewReason) {
    long userId = userId(userName);
    jdbc.update(
        connection -> {
          PreparedStatement statement =
              connection.prepareStatement(
                  "INSERT INTO lab_reservation"
                      + "(user_id,equipment_id,slot_start,slot_end,purpose,status,review_reason)"
                      + " VALUES (?,?,?,?,?,?,?)");
          Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
          statement.setLong(1, userId);
          statement.setLong(2, equipment);
          statement.setTimestamp(3, Timestamp.from(Instant.parse(slotStart)), utc);
          statement.setTimestamp(
              4, Timestamp.from(Instant.parse(slotStart).plusSeconds(1800)), utc);
          statement.setString(5, purpose);
          statement.setString(6, status);
          statement.setString(7, reviewReason);
          return statement;
        });
    return jdbc.queryForObject(
        "SELECT MAX(reservation_id) FROM lab_reservation WHERE user_id=? AND equipment_id=?",
        Long.class,
        userId,
        equipment);
  }

  private long insertReservation(
      String userName, long equipment, String slotStart, String purpose, String status) {
    return insertReservation(userName, equipment, slotStart, purpose, status, null);
  }

  private long userId(String userName) {
    return jdbc.queryForObject(
        "SELECT user_id FROM sys_user WHERE user_name=?", Long.class, userName);
  }

  private String reservationStatus(long reservationId) {
    return jdbc.queryForObject(
        "SELECT status FROM lab_reservation WHERE reservation_id=?",
        String.class,
        reservationId);
  }

  private void seedFiveStatuses() {
    insertReservation(USER, equipmentId, "2030-05-01T00:30:00Z", "已过期", "EXPIRED");
    insertReservation(USER, equipmentId, "2030-05-01T01:30:00Z", "待审批", "PENDING");
    insertReservation(USER, equipmentId, "2030-05-01T02:00:00Z", "已批准", "APPROVED");
    insertReservation(
        USER, equipmentId, "2030-05-01T02:30:00Z", "已驳回", "REJECTED", "资料不全");
    insertReservation(USER, equipmentId, "2030-05-01T03:00:00Z", "已取消", "CANCELLED");
  }

  @Test
  void adminQueriesAllReservationsByDefault() throws Exception {
    seedFiveStatuses();

    mvc.perform(get("/lab/reservations").header("Authorization", adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.length()").value(5))
        .andExpect(jsonPath("$.data[0].status").value("CANCELLED"))
        .andExpect(jsonPath("$.data[0].equipmentName").value("显微镜"))
        .andExpect(jsonPath("$.data[0].applicantName").value("总览用户"))
        .andExpect(jsonPath("$.data[0].slotStart").value("2030-05-01T03:00:00Z"))
        .andExpect(jsonPath("$.data[0].slotEnd").value("2030-05-01T03:30:00Z"))
        .andExpect(jsonPath("$.data[0].purpose").value("已取消"))
        .andExpect(jsonPath("$.data[4].status").value("EXPIRED"));
  }

  @Test
  void filtersByEachOfFiveStatuses() throws Exception {
    seedFiveStatuses();

    for (String status : List.of("PENDING", "APPROVED", "REJECTED", "CANCELLED", "EXPIRED")) {
      mvc.perform(
              get("/lab/reservations")
                  .param("status", status)
                  .header("Authorization", adminToken))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.code").value(200))
          .andExpect(jsonPath("$.data.length()").value(1))
          .andExpect(jsonPath("$.data[0].status").value(status));
    }
  }

  @Test
  void rejectsInvalidStatusWithBadRequest() throws Exception {
    seedFiveStatuses();

    mvc.perform(
            get("/lab/reservations")
                .param("status", "UNKNOWN")
                .header("Authorization", adminToken))
        .andExpect(status().isBadRequest());
    mvc.perform(
            get("/lab/reservations")
                .param("status", "pending")
                .header("Authorization", adminToken))
        .andExpect(status().isBadRequest());
  }

  @Test
  void rejectsNonAdminAndAnonymous() throws Exception {
    mvc.perform(get("/lab/reservations").header("Authorization", userToken))
        .andExpect(status().isForbidden());
    mvc.perform(get("/lab/reservations")).andExpect(status().isUnauthorized());
    mvc.perform(get("/lab/reservations").param("status", "PENDING"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void emptyStatusBehavesLikeAll() throws Exception {
    insertReservation(USER, equipmentId, "2030-05-01T01:30:00Z", "待审批", "PENDING");
    insertReservation(USER, equipmentId, "2030-05-01T02:00:00Z", "已取消", "CANCELLED");

    mvc.perform(
            get("/lab/reservations").param("status", "").header("Authorization", adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(2));
  }

  @Test
  void ordersBySlotStartDescending() throws Exception {
    insertReservation(USER, equipmentId, "2030-05-01T01:30:00Z", "较早", "PENDING");
    insertReservation(USER, equipmentId, "2030-05-01T02:00:00Z", "居中", "CANCELLED");
    insertReservation(USER, equipmentId, "2030-05-01T02:30:00Z", "最晚", "EXPIRED");

    mvc.perform(get("/lab/reservations").header("Authorization", adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].slotStart").value("2030-05-01T02:30:00Z"))
        .andExpect(jsonPath("$.data[1].slotStart").value("2030-05-01T02:00:00Z"))
        .andExpect(jsonPath("$.data[2].slotStart").value("2030-05-01T01:30:00Z"));
  }

  @Test
  void projectsStartedPendingAsExpiredAndPersists() throws Exception {
    long duePending =
        insertReservation(USER, equipmentId, "2030-05-01T00:30:00Z", "已开始", "PENDING");

    mvc.perform(get("/lab/reservations").header("Authorization", adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].status").value("EXPIRED"))
        .andExpect(jsonPath("$.data[0].reviewReason").doesNotExist());

    assertThat(reservationStatus(duePending)).isEqualTo("EXPIRED");
  }

  @Test
  void exposesReviewReasonOnlyForRejected() throws Exception {
    seedFiveStatuses();

    mvc.perform(
            get("/lab/reservations").param("status", "REJECTED")
                .header("Authorization", adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].reviewReason").value("资料不全"));

    for (String status : List.of("PENDING", "APPROVED", "CANCELLED", "EXPIRED")) {
      mvc.perform(
              get("/lab/reservations").param("status", status)
                  .header("Authorization", adminToken))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data[0].reviewReason").doesNotExist());
    }
  }

  @Test
  void mineExposesOwnReviewReason() throws Exception {
    insertReservation(
        USER, equipmentId, "2030-05-01T02:30:00Z", "我的驳回", "REJECTED", "用途不明确");

    mvc.perform(get("/lab/reservations/mine").header("Authorization", userToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].status").value("REJECTED"))
        .andExpect(jsonPath("$.data[0].reviewReason").value("用途不明确"));
  }

  @Test
  void detailHidesOthersReviewReasonFromRegularUser() throws Exception {
    long otherReservation =
        insertReservation(
            OTHER, equipmentId, "2030-05-01T02:30:00Z", "他人驳回", "REJECTED", "他人原因");

    MvcResult forbidden =
        mvc.perform(
                get("/lab/reservations/{reservationId}", otherReservation)
                    .header("Authorization", userToken))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.msg").value("预约不存在"))
            .andReturn();
    MvcResult missing =
        mvc.perform(
                get("/lab/reservations/{reservationId}", 999999)
                    .header("Authorization", userToken))
            .andExpect(status().isNotFound())
            .andReturn();

    assertThat(forbidden.getResponse().getContentAsString())
        .isEqualTo(missing.getResponse().getContentAsString());
    assertThat(forbidden.getResponse().getContentAsString()).doesNotContain("他人原因");
  }

  @Test
  void adminDetailExposesReviewReason() throws Exception {
    long otherReservation =
        insertReservation(
            OTHER, equipmentId, "2030-05-01T02:30:00Z", "他人驳回", "REJECTED", "设备维护");

    mvc.perform(
            get("/lab/reservations/{reservationId}", otherReservation)
                .header("Authorization", adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("REJECTED"))
        .andExpect(jsonPath("$.data.reviewReason").value("设备维护"));
  }

  @Test
  void doesNotExposeAuditFieldsAndKeepsPendingSemantics() throws Exception {
    long pending =
        insertReservation(USER, equipmentId, "2030-05-01T01:30:00Z", "待审批", "PENDING");
    insertReservation(USER, equipmentId, "2030-05-01T02:00:00Z", "已批准", "APPROVED");
    insertReservation(
        USER, equipmentId, "2030-05-01T02:30:00Z", "已驳回", "REJECTED", "原因");

    mvc.perform(get("/lab/reservations").header("Authorization", adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].reviewedBy").doesNotExist())
        .andExpect(jsonPath("$.data[0].reviewedAt").doesNotExist())
        .andExpect(jsonPath("$.data[0].cancelledAt").doesNotExist());

    mvc.perform(get("/lab/reservations/pending").header("Authorization", adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].reservationId").value(pending))
        .andExpect(jsonPath("$.data[0].status").value("PENDING"));
  }
}
