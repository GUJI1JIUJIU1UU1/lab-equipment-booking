package com.lab.share.auth.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.repository.UserRepository;
import com.lab.share.auth.security.TokenService;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReservationReviewIntegrationTest {
  @TestConfiguration
  static class TimeConfig {
    @Bean
    @Primary
    Clock reviewClock() {
      return Clock.fixed(Instant.parse("2030-05-01T01:00:00Z"), ZoneOffset.UTC);
    }
  }

  private static final String CURRENT_USER = "review_user";
  private static final String ADMIN_ONE = "review_admin";
  private static final String ADMIN_TWO = "review_admin_two";
  private static final List<String> USER_NAMES = List.of(CURRENT_USER, ADMIN_ONE, ADMIN_TWO);
  private static final List<String> EQUIPMENT_CODES =
      List.of("V001", "V002", "V003", "V004", "V005", "V006");

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired JdbcTemplate jdbc;
  @Autowired UserRepository users;
  @Autowired TokenService tokens;
  @Autowired ReservationService reservationService;
  @SpyBean ReservationRepository reservations;
  @SpyBean ReservationReviewTransactionService reviewTransactions;

  private String userToken;
  private String adminToken;
  private String secondAdminToken;

  @BeforeEach
  void setup() {
    cleanupSyntheticData();
    userToken = "Bearer " + tokens.issue(createUser(CURRENT_USER, "预约用户", "user"));
    adminToken = "Bearer " + tokens.issue(createUser(ADMIN_ONE, "审批管理员", "admin"));
    secondAdminToken = "Bearer " + tokens.issue(createUser(ADMIN_TWO, "第二管理员", "admin"));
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
            + "('V001','V002','V003','V004','V005','V006'))");
    jdbc.update(
        "DELETE FROM lab_equipment "
            + "WHERE code IN ('V001','V002','V003','V004','V005','V006')");
    jdbc.update(
        "DELETE FROM auth_session WHERE user_id IN "
            + "(SELECT user_id FROM sys_user WHERE user_name IN "
            + "('review_user','review_admin','review_admin_two'))");
    jdbc.update(
        "DELETE FROM sys_user WHERE user_name IN "
            + "('review_user','review_admin','review_admin_two')");
  }

  private long createEquipment(String code, String status) {
    jdbc.update(
        "INSERT INTO lab_equipment(code,name,location,description,status) VALUES (?,?,?,?,?)",
        code,
        "显微镜",
        "A101",
        "测试设备",
        status);
    return jdbc.queryForObject(
        "SELECT equipment_id FROM lab_equipment WHERE code=?", Long.class, code);
  }

  private long insertReservation(
      String userName,
      long equipmentId,
      String slotStart,
      String slotEnd,
      String purpose,
      String status) {
    long userId = userId(userName);
    jdbc.update(
        connection -> {
          PreparedStatement statement =
              connection.prepareStatement(
                  "INSERT INTO lab_reservation"
                      + "(user_id,equipment_id,slot_start,slot_end,purpose,status)"
                      + " VALUES (?,?,?,?,?,?)");
          Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
          statement.setLong(1, userId);
          statement.setLong(2, equipmentId);
          statement.setTimestamp(3, Timestamp.from(Instant.parse(slotStart)), utc);
          statement.setTimestamp(4, Timestamp.from(Instant.parse(slotEnd)), utc);
          statement.setString(5, purpose);
          statement.setString(6, status);
          return statement;
        });
    return jdbc.queryForObject(
        "SELECT MAX(reservation_id) FROM lab_reservation WHERE user_id=? AND equipment_id=?",
        Long.class,
        userId,
        equipmentId);
  }

  private long insertPending(long equipmentId, String slotStart, String purpose) {
    return insertReservation(
        CURRENT_USER,
        equipmentId,
        slotStart,
        Instant.parse(slotStart).plusSeconds(1800).toString(),
        purpose,
        "PENDING");
  }

  private ResultActions review(long reservationId, Map<String, Object> body) throws Exception {
    return review(reservationId, adminToken, body);
  }

  private ResultActions review(long reservationId, String token, Map<String, Object> body)
      throws Exception {
    return mvc.perform(
        put("/lab/reservations/{reservationId}/review", reservationId)
            .header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(body)));
  }

  private ResultActions approve(long reservationId) throws Exception {
    return review(reservationId, Map.of("action", "APPROVE"));
  }

  private ResultActions reject(long reservationId, String reason) throws Exception {
    return review(reservationId, Map.of("action", "REJECT", "reason", reason));
  }

  private ResultActions pending(String token) throws Exception {
    return mvc.perform(get("/lab/reservations/pending").header("Authorization", token));
  }

  private String reservationStatus(long reservationId) {
    return jdbc.queryForObject(
        "SELECT status FROM lab_reservation WHERE reservation_id=?",
        String.class,
        reservationId);
  }

  private Timestamp activeSlot(long reservationId) {
    return jdbc.queryForObject(
        "SELECT active_slot FROM lab_reservation WHERE reservation_id=?",
        Timestamp.class,
        reservationId);
  }

  private Timestamp reviewedAt(long reservationId) {
    return jdbc.queryForObject(
        "SELECT reviewed_at FROM lab_reservation WHERE reservation_id=?",
        (rs, rowNum) ->
            rs.getTimestamp("reviewed_at", Calendar.getInstance(TimeZone.getTimeZone("UTC"))),
        reservationId);
  }

  private Long reviewedBy(long reservationId) {
    return jdbc.queryForObject(
        "SELECT reviewed_by FROM lab_reservation WHERE reservation_id=?",
        Long.class,
        reservationId);
  }

  private String reviewReason(long reservationId) {
    return jdbc.queryForObject(
        "SELECT review_reason FROM lab_reservation WHERE reservation_id=?",
        String.class,
        reservationId);
  }

  private long userId(String userName) {
    return jdbc.queryForObject(
        "SELECT user_id FROM sys_user WHERE user_name=?", Long.class, userName);
  }

  private static void awaitLatch(CountDownLatch latch) {
    try {
      latch.await();
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(exception);
    }
  }

  @Test
  void approveFuturePendingWritesAuditFieldsAndKeepsActiveSlot() throws Exception {
    long equipmentId = createEquipment("V001", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "待审批预约");

    approve(reservationId)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.reservationId").value(reservationId))
        .andExpect(jsonPath("$.data.status").value("APPROVED"))
        .andExpect(jsonPath("$.data.length()").value(7));

    assertThat(reservationStatus(reservationId)).isEqualTo("APPROVED");
    assertThat(activeSlot(reservationId)).isNotNull();
    assertThat(reviewedBy(reservationId)).isEqualTo(userId(ADMIN_ONE));
    assertThat(reviewedAt(reservationId).toInstant())
        .isEqualTo(Instant.parse("2030-05-01T01:00:00Z"));
    assertThat(reviewReason(reservationId)).isNull();

    InOrder locks = inOrder(reservations);
    locks.verify(reservations).lockEquipment(equipmentId);
    locks.verify(reservations).lockReviewById(reservationId);
    locks
        .verify(reservations)
        .approve(reservationId, userId(ADMIN_ONE), Instant.parse("2030-05-01T01:00:00Z"));
  }

  @Test
  void approveMaintenanceEquipmentReturnsUnavailable() throws Exception {
    long equipmentId = createEquipment("V002", "MAINTENANCE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "维护设备待审批");

    approve(reservationId)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.bizCode").value("EQUIPMENT_UNAVAILABLE"));

    assertThat(reservationStatus(reservationId)).isEqualTo("PENDING");
    assertThat(reviewedAt(reservationId)).isNull();
    assertThat(reviewedBy(reservationId)).isNull();
    assertThat(activeSlot(reservationId)).isNotNull();
  }

  @Test
  void rejectFuturePendingStoresStrippedReasonAndReleasesSlot() throws Exception {
    long equipmentId = createEquipment("V003", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "待驳回预约");
    assertThat(activeSlot(reservationId)).isNotNull();

    reject(reservationId, "  不符合规范  ")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.status").value("REJECTED"));

    assertThat(reservationStatus(reservationId)).isEqualTo("REJECTED");
    assertThat(reviewReason(reservationId)).isEqualTo("不符合规范");
    assertThat(reviewedBy(reservationId)).isEqualTo(userId(ADMIN_ONE));
    assertThat(activeSlot(reservationId)).isNull();
  }

  @Test
  void rejectMaintenanceEquipmentSucceeds() throws Exception {
    long equipmentId = createEquipment("V004", "MAINTENANCE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "维护设备可驳回");

    reject(reservationId, "设备维护，驳回申请")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("REJECTED"));

    assertThat(reservationStatus(reservationId)).isEqualTo("REJECTED");
    assertThat(reviewReason(reservationId)).isEqualTo("设备维护，驳回申请");
  }

  @Test
  void repeatedApprovalIsIdempotentWithoutRewritingAuditFields() throws Exception {
    long equipmentId = createEquipment("V001", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "重复批准");

    approve(reservationId).andExpect(status().isOk());
    Timestamp firstReviewedAt = reviewedAt(reservationId);
    Long firstReviewedBy = reviewedBy(reservationId);

    approve(reservationId)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("APPROVED"));

    assertThat(reviewedAt(reservationId)).isEqualTo(firstReviewedAt);
    assertThat(reviewedBy(reservationId)).isEqualTo(firstReviewedBy);
    assertThat(reservationStatus(reservationId)).isEqualTo("APPROVED");
    verify(reservations, times(1)).approve(anyLong(), anyLong(), any(Instant.class));
  }

  @Test
  void repeatedRejectionIsIdempotentWithoutRewritingAuditFields() throws Exception {
    long equipmentId = createEquipment("V002", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "重复驳回");

    reject(reservationId, "第一次驳回").andExpect(status().isOk());
    Timestamp firstReviewedAt = reviewedAt(reservationId);
    Long firstReviewedBy = reviewedBy(reservationId);

    reject(reservationId, "第二次驳回")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("REJECTED"));

    assertThat(reviewReason(reservationId)).isEqualTo("第一次驳回");
    assertThat(reviewedAt(reservationId)).isEqualTo(firstReviewedAt);
    assertThat(reviewedBy(reservationId)).isEqualTo(firstReviewedBy);
    verify(reservations, times(1))
        .reject(anyLong(), any(String.class), anyLong(), any(Instant.class));
  }

  @Test
  void rejectAfterApprovalReturnsConflictWithoutOverwrite() throws Exception {
    long equipmentId = createEquipment("V003", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "跨动作审批");

    approve(reservationId).andExpect(status().isOk());

    reject(reservationId, "试图覆盖批准")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.bizCode").value("STATUS_CONFLICT"));

    assertThat(reservationStatus(reservationId)).isEqualTo("APPROVED");
    assertThat(reviewReason(reservationId)).isNull();
  }

  @Test
  void approveAfterRejectionReturnsConflictWithoutOverwrite() throws Exception {
    long equipmentId = createEquipment("V004", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "跨动作审批");

    reject(reservationId, "先驳回").andExpect(status().isOk());

    approve(reservationId)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.bizCode").value("STATUS_CONFLICT"));

    assertThat(reservationStatus(reservationId)).isEqualTo("REJECTED");
    assertThat(reviewReason(reservationId)).isEqualTo("先驳回");
  }

  @Test
  void cancelledReservationCannotBeReviewed() throws Exception {
    long equipmentId = createEquipment("V005", "AVAILABLE");
    long reservationId =
        insertReservation(
            CURRENT_USER,
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "已取消预约",
            "CANCELLED");

    approve(reservationId).andExpect(status().isConflict());
    reject(reservationId, "已取消仍驳回").andExpect(status().isConflict());

    assertThat(reservationStatus(reservationId)).isEqualTo("CANCELLED");
    assertThat(reviewReason(reservationId)).isNull();
    assertThat(reviewedAt(reservationId)).isNull();
  }

  @Test
  void expiredReservationCannotBeReviewed() throws Exception {
    long equipmentId = createEquipment("V006", "AVAILABLE");
    long reservationId =
        insertReservation(
            CURRENT_USER,
            equipmentId,
            "2030-04-30T00:30:00Z",
            "2030-04-30T01:00:00Z",
            "已过期预约",
            "EXPIRED");

    approve(reservationId).andExpect(status().isConflict());
    reject(reservationId, "已过期仍驳回").andExpect(status().isConflict());

    assertThat(reservationStatus(reservationId)).isEqualTo("EXPIRED");
    assertThat(reviewReason(reservationId)).isNull();
    assertThat(reviewedAt(reservationId)).isNull();
  }

  @Test
  void startedPendingApprovalPersistsExpiredBeforeConflict() throws Exception {
    long equipmentId = createEquipment("V001", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-01T00:30:00Z", "已开始待审批");

    approve(reservationId)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.bizCode").value("STATUS_CONFLICT"));

    assertThat(reservationStatus(reservationId)).isEqualTo("EXPIRED");
    assertThat(activeSlot(reservationId)).isNull();
    assertThat(reviewedAt(reservationId)).isNull();
    assertThat(reviewedBy(reservationId)).isNull();
  }

  @Test
  void startedPendingRejectionPersistsExpiredBeforeConflict() throws Exception {
    long equipmentId = createEquipment("V002", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-01T00:30:00Z", "已开始待驳回");

    reject(reservationId, "已开始仍驳回")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.bizCode").value("STATUS_CONFLICT"));

    assertThat(reservationStatus(reservationId)).isEqualTo("EXPIRED");
    assertThat(reviewReason(reservationId)).isNull();
    assertThat(reviewedAt(reservationId)).isNull();
  }

  @Test
  void rejectWithoutReasonReturnsBadRequest() throws Exception {
    long equipmentId = createEquipment("V003", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "缺少驳回原因");

    review(reservationId, Map.of("action", "REJECT")).andExpect(status().isBadRequest());

    assertThat(reservationStatus(reservationId)).isEqualTo("PENDING");
    assertThat(reviewReason(reservationId)).isNull();
  }

  @Test
  void rejectBlankReasonReturnsBadRequest() throws Exception {
    long equipmentId = createEquipment("V004", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "空白驳回原因");

    reject(reservationId, "").andExpect(status().isBadRequest());
    reject(reservationId, "   ").andExpect(status().isBadRequest());
    reject(reservationId, "\u3000").andExpect(status().isBadRequest());

    assertThat(reservationStatus(reservationId)).isEqualTo("PENDING");
    assertThat(reviewReason(reservationId)).isNull();
  }

  @Test
  void rejectExactlyTwoHundredCodePointsSucceeds() throws Exception {
    long equipmentId = createEquipment("V005", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "两百码点驳回");
    String reason = "测".repeat(200);

    reject(reservationId, reason)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("REJECTED"));

    String stored = reviewReason(reservationId);
    assertThat(stored.codePointCount(0, stored.length())).isEqualTo(200);
    assertThat(stored).isEqualTo(reason);
  }

  @Test
  void rejectTwoHundredOneCodePointsReturnsBadRequest() throws Exception {
    long equipmentId = createEquipment("V006", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "超长驳回原因");

    reject(reservationId, "测".repeat(201)).andExpect(status().isBadRequest());

    assertThat(reservationStatus(reservationId)).isEqualTo("PENDING");
    assertThat(reviewReason(reservationId)).isNull();
  }

  @Test
  void rejectTwoHundredOneRawCodePointsDespiteStrippableReturnsBadRequest() throws Exception {
    long equipmentId = createEquipment("V001", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "原始长度判定");
    String reason = " " + "测".repeat(199) + " ";
    assertThat(reason.codePointCount(0, reason.length())).isEqualTo(201);
    assertThat(reason.strip().codePointCount(0, reason.strip().length())).isEqualTo(199);

    reject(reservationId, reason).andExpect(status().isBadRequest());

    assertThat(reservationStatus(reservationId)).isEqualTo("PENDING");
  }

  @Test
  void rejectReasonIsStrippedAndInnerSpacesKept() throws Exception {
    long equipmentId = createEquipment("V002", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "首尾空白");

    reject(reservationId, "\u3000 理由 说明 \u3000").andExpect(status().isOk());

    assertThat(reviewReason(reservationId)).isEqualTo("理由 说明");
  }

  @Test
  void approveIgnoresReasonAndRejectsUnknownFields() throws Exception {
    long equipmentId = createEquipment("V003", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "批准携带原因");
    long otherReservation = insertPending(equipmentId, "2030-05-02T01:00:00Z", "未知字段");

    review(reservationId, Map.of("action", "APPROVE", "reason", "忽略我"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("APPROVED"));
    assertThat(reviewReason(reservationId)).isNull();

    review(otherReservation, Map.of("action", "APPROVE", "unexpected", "x"))
        .andExpect(status().isBadRequest());
    assertThat(reservationStatus(otherReservation)).isEqualTo("PENDING");
  }

  @Test
  void reviewPermissionsAndIdValidation() throws Exception {
    long equipmentId = createEquipment("V004", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "权限校验");

    review(reservationId, userToken, Map.of("action", "APPROVE"))
        .andExpect(status().isForbidden());
    pending(userToken).andExpect(status().isForbidden());
    mvc.perform(get("/lab/reservations/pending")).andExpect(status().isUnauthorized());
    mvc.perform(
            put("/lab/reservations/{reservationId}/review", reservationId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("action", "APPROVE"))))
        .andExpect(status().isUnauthorized());

    approve(999999).andExpect(status().isNotFound());
    review(0, Map.of("action", "APPROVE")).andExpect(status().isBadRequest());
    review(-1, Map.of("action", "APPROVE")).andExpect(status().isBadRequest());

    assertThat(reservationStatus(reservationId)).isEqualTo("PENDING");
  }

  @Test
  void pendingReturnsOnlyFuturePendingReservations() throws Exception {
    long firstEquipment = createEquipment("V001", "AVAILABLE");
    long secondEquipment = createEquipment("V002", "AVAILABLE");
    long firstPending = insertPending(firstEquipment, "2030-05-02T00:30:00Z", "未来待审批一");
    long secondPending = insertPending(secondEquipment, "2030-05-03T00:30:00Z", "未来待审批二");
    long duePending = insertPending(firstEquipment, "2030-05-01T00:30:00Z", "已开始待审批");
    insertReservation(
        CURRENT_USER,
        secondEquipment,
        "2030-05-02T00:30:00Z",
        "2030-05-02T01:00:00Z",
        "已批准",
        "APPROVED");
    insertReservation(
        CURRENT_USER,
        firstEquipment,
        "2030-05-04T00:30:00Z",
        "2030-05-04T01:00:00Z",
        "已取消",
        "CANCELLED");
    insertReservation(
        CURRENT_USER,
        secondEquipment,
        "2030-05-05T00:30:00Z",
        "2030-05-05T01:00:00Z",
        "已驳回",
        "REJECTED");
    insertReservation(
        CURRENT_USER,
        secondEquipment,
        "2030-04-30T00:30:00Z",
        "2030-04-30T01:00:00Z",
        "已过期",
        "EXPIRED");

    pending(adminToken)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.length()").value(2))
        .andExpect(jsonPath("$.data[0].reservationId").value(firstPending))
        .andExpect(jsonPath("$.data[1].reservationId").value(secondPending))
        .andExpect(jsonPath("$.data[0].status").value("PENDING"))
        .andExpect(jsonPath("$.data[1].status").value("PENDING"))
        .andExpect(jsonPath("$.data[0].length()").value(7));

    assertThat(reservationStatus(duePending)).isEqualTo("EXPIRED");
  }

  @Test
  void pendingExpiresAtMostOneHundredPerCall() throws Exception {
    long equipmentId = createEquipment("V001", "AVAILABLE");
    ArrayList<Long> reservationIds = new ArrayList<>();
    Instant firstSlot = Instant.parse("2030-01-01T00:00:00Z");
    for (int i = 0; i < 105; i++) {
      Instant slotStart = firstSlot.plusSeconds(i * 1800L);
      reservationIds.add(
          insertReservation(
              CURRENT_USER,
              equipmentId,
              slotStart.toString(),
              slotStart.plusSeconds(1800).toString(),
              "批量待审批" + i,
              "PENDING"));
    }

    pending(adminToken)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(0));

    int expired = 0;
    int remaining = 0;
    for (Long reservationId : reservationIds) {
      if ("EXPIRED".equals(reservationStatus(reservationId))) {
        expired++;
      } else if ("PENDING".equals(reservationStatus(reservationId))) {
        remaining++;
      }
    }
    assertThat(expired).isEqualTo(100);
    assertThat(remaining).isEqualTo(5);

    pending(adminToken).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(0));

    int expiredAfterSecondCall = 0;
    for (Long reservationId : reservationIds) {
      if ("EXPIRED".equals(reservationStatus(reservationId))) {
        expiredAfterSecondCall++;
      }
    }
    assertThat(expiredAfterSecondCall).isEqualTo(105);
  }

  @Test
  void pendingPersistsDuePendingAsExpired() throws Exception {
    long equipmentId = createEquipment("V002", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-01T00:30:00Z", "列表触发过期");
    assertThat(activeSlot(reservationId)).isNotNull();

    pending(adminToken).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(0));

    assertThat(reservationStatus(reservationId)).isEqualTo("EXPIRED");
    assertThat(activeSlot(reservationId)).isNull();
  }

  @Test
  void pendingOrdersBySlotStartThenId() throws Exception {
    long firstEquipment = createEquipment("V001", "AVAILABLE");
    long secondEquipment = createEquipment("V002", "AVAILABLE");
    long sameSlotFirst = insertPending(firstEquipment, "2030-05-02T00:30:00Z", "同时段第一");
    long sameSlotSecond = insertPending(secondEquipment, "2030-05-02T00:30:00Z", "同时段第二");
    long laterSlot = insertPending(firstEquipment, "2030-05-03T00:30:00Z", "更晚时段");
    long middleSlot = insertPending(firstEquipment, "2030-05-02T01:00:00Z", "中间时段");

    pending(adminToken)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(4))
        .andExpect(jsonPath("$.data[0].reservationId").value(sameSlotFirst))
        .andExpect(jsonPath("$.data[1].reservationId").value(sameSlotSecond))
        .andExpect(jsonPath("$.data[2].reservationId").value(middleSlot))
        .andExpect(jsonPath("$.data[3].reservationId").value(laterSlot));
  }

  @Test
  void concurrentApprovalsBothReturnOk() throws Exception {
    long equipmentId = createEquipment("V005", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "并发批准");
    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService pool = Executors.newFixedThreadPool(2);
    List<Future<MvcResult>> results = new ArrayList<>();
    try {
      for (String token : List.of(adminToken, secondAdminToken)) {
        results.add(
            pool.submit(
                () -> {
                  ready.countDown();
                  awaitLatch(start);
                  return review(reservationId, token, Map.of("action", "APPROVE")).andReturn();
                }));
      }
      ready.await();
      start.countDown();

      for (Future<MvcResult> result : results) {
        assertThat(result.get().getResponse().getStatus()).isEqualTo(200);
      }
      assertThat(reservationStatus(reservationId)).isEqualTo("APPROVED");
      assertThat(reviewedAt(reservationId)).isNotNull();
      assertThat(reviewedBy(reservationId)).isIn(userId(ADMIN_ONE), userId(ADMIN_TWO));
      verify(reservations, times(1)).approve(anyLong(), anyLong(), any(Instant.class));
    } finally {
      start.countDown();
      pool.shutdownNow();
    }
  }

  @Test
  void concurrentRejectionsPreserveOneReason() throws Exception {
    long equipmentId = createEquipment("V006", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "并发驳回");
    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService pool = Executors.newFixedThreadPool(2);
    List<Future<MvcResult>> results = new ArrayList<>();
    try {
      List<Map<String, Object>> bodies =
          List.of(Map.of("action", "REJECT", "reason", "原因甲"), Map.of("action", "REJECT", "reason", "原因乙"));
      List<String> tokens = List.of(adminToken, secondAdminToken);
      for (int i = 0; i < 2; i++) {
        Map<String, Object> body = bodies.get(i);
        String token = tokens.get(i);
        results.add(
            pool.submit(
                () -> {
                  ready.countDown();
                  awaitLatch(start);
                  return review(reservationId, token, body).andReturn();
                }));
      }
      ready.await();
      start.countDown();

      for (Future<MvcResult> result : results) {
        assertThat(result.get().getResponse().getStatus()).isEqualTo(200);
      }
      assertThat(reservationStatus(reservationId)).isEqualTo("REJECTED");
      assertThat(reviewReason(reservationId)).isIn("原因甲", "原因乙");
      verify(reservations, times(1))
          .reject(anyLong(), any(String.class), anyLong(), any(Instant.class));
    } finally {
      start.countDown();
      pool.shutdownNow();
    }
  }

  @Test
  void concurrentApprovalAndRejectionOneWins() throws Exception {
    long equipmentId = createEquipment("V001", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "批准驳回竞争");
    CountDownLatch lockAttempts = new CountDownLatch(2);
    doAnswer(
            invocation -> {
              lockAttempts.countDown();
              awaitLatch(lockAttempts);
              return invocation.callRealMethod();
            })
        .when(reservations)
        .lockEquipment(equipmentId);
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      Future<MvcResult> approval =
          pool.submit(() -> approve(reservationId).andReturn());
      Future<MvcResult> rejection =
          pool.submit(() -> reject(reservationId, "竞争驳回").andReturn());

      int approvalStatus = approval.get().getResponse().getStatus();
      int rejectionStatus = rejection.get().getResponse().getStatus();

      assertThat(List.of(approvalStatus, rejectionStatus)).containsExactlyInAnyOrder(200, 409);
      if (approvalStatus == 200) {
        assertThat(reservationStatus(reservationId)).isEqualTo("APPROVED");
        assertThat(reviewReason(reservationId)).isNull();
        assertThat(reviewedBy(reservationId)).isEqualTo(userId(ADMIN_ONE));
        assertThat(activeSlot(reservationId)).isNotNull();
      } else {
        assertThat(reservationStatus(reservationId)).isEqualTo("REJECTED");
        assertThat(reviewReason(reservationId)).isEqualTo("竞争驳回");
        assertThat(activeSlot(reservationId)).isNull();
      }
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void concurrentApprovalAndUserCancellationFollowTransitionRules() throws Exception {
    long equipmentId = createEquipment("V003", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "审批取消竞争");
    CountDownLatch lockAttempts = new CountDownLatch(2);
    doAnswer(
            invocation -> {
              lockAttempts.countDown();
              awaitLatch(lockAttempts);
              return invocation.callRealMethod();
            })
        .when(reservations)
        .lockEquipment(equipmentId);
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      Future<MvcResult> approval = pool.submit(() -> approve(reservationId).andReturn());
      Future<MvcResult> cancellation =
          pool.submit(
              () ->
                  mvc.perform(
                          post("/lab/reservations/{reservationId}/cancel", reservationId)
                              .header("Authorization", userToken))
                      .andReturn());

      int approvalStatus = approval.get().getResponse().getStatus();
      int cancellationStatus = cancellation.get().getResponse().getStatus();

      assertThat(cancellationStatus).isEqualTo(200);
      assertThat(approvalStatus).isIn(200, 409);
      assertThat(reservationStatus(reservationId)).isEqualTo("CANCELLED");
      assertThat(activeSlot(reservationId)).isNull();
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void secondReviewDeadlockIsNotRetriedAgain() throws Exception {
    long equipmentId = createEquipment("V004", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "第二次死锁停止");
    CannotAcquireLockException deadlock =
        new CannotAcquireLockException("deadlock", new SQLException("deadlock", "40001", 1213));
    doAnswer(invocation -> {
          throw deadlock;
        })
        .when(reservations)
        .approve(anyLong(), anyLong(), any(Instant.class));

    assertThatThrownBy(
            () ->
                reservationService.review(
                    userId(ADMIN_ONE),
                    reservationId,
                    new ReservationDtos.ReviewInput("APPROVE", null)))
        .isSameAs(deadlock);

    verify(reviewTransactions, times(2))
        .review(anyLong(), anyLong(), anyLong(), any(String.class), any());
    assertThat(reservationStatus(reservationId)).isEqualTo("PENDING");
  }

  @Test
  void reviewDeadlockRollsBackAndRetriesOnce() throws Exception {
    long equipmentId = createEquipment("V002", "AVAILABLE");
    long reservationId = insertPending(equipmentId, "2030-05-02T00:30:00Z", "审批死锁重试");
    CannotAcquireLockException deadlock =
        new CannotAcquireLockException("deadlock", new SQLException("deadlock", "40001", 1213));
    doAnswer(
            invocation -> {
              jdbc.update(
                  "UPDATE lab_reservation SET purpose='审批第一次事务临时修改' "
                      + "WHERE reservation_id=?",
                  reservationId);
              throw deadlock;
            })
        .doCallRealMethod()
        .when(reservations)
        .approve(anyLong(), anyLong(), any(Instant.class));

    approve(reservationId)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("APPROVED"));

    verify(reviewTransactions, times(2))
        .review(anyLong(), anyLong(), anyLong(), any(String.class), any());
    verify(reservations, times(2)).approve(anyLong(), anyLong(), any(Instant.class));
    assertThat(reservationStatus(reservationId)).isEqualTo("APPROVED");
    assertThat(
            jdbc.queryForObject(
                "SELECT purpose FROM lab_reservation WHERE reservation_id=?",
                String.class,
                reservationId))
        .isEqualTo("审批死锁重试");
  }
}
