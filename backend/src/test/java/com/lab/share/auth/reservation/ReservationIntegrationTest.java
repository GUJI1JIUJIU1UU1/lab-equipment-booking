package com.lab.share.auth.reservation;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.exception.ApiException;
import com.lab.share.auth.repository.SessionRepository;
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
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReservationIntegrationTest {
  @TestConfiguration
  static class TimeConfig {
    @Bean
    @Primary
    Clock reservationClock() {
      return Clock.fixed(Instant.parse("2030-05-01T01:00:00Z"), ZoneOffset.UTC);
    }
  }

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired JdbcTemplate jdbc;
  @Autowired UserRepository users;
  @Autowired SessionRepository sessions;
  @Autowired TokenService tokens;
  @SpyBean ReservationRepository reservations;
  @Autowired ReservationExpirationService expirationService;
  @Autowired ReservationExpirationScheduler expirationScheduler;
  @Autowired TransactionTemplate transactions;
  @SpyBean ReservationExpirationTransactionService expirationTransactions;
  @Autowired ReservationService reservationService;
  @SpyBean ReservationCancellationTransactionService cancellationTransactions;

  private String userToken;
  private String adminToken;

  @BeforeEach
  void setup() {
    cleanupSyntheticData();

    User user = new User();
    user.setUserName("reservation_user");
    user.setNickName("预约用户");
    user.setRole("user");
    user.setPassword("unused-test-hash");
    User saved = users.saveAndFlush(user);
    userToken = "Bearer " + tokens.issue(saved);

    User admin = new User();
    admin.setUserName("reservation_admin");
    admin.setNickName("预约管理员");
    admin.setRole("admin");
    admin.setPassword("unused-test-hash");
    User adminSaved = users.saveAndFlush(admin);
    adminToken = "Bearer " + tokens.issue(adminSaved);
  }

  @AfterEach
  void cleanup() {
    cleanupSyntheticData();
  }

  private void cleanupSyntheticData() {
    jdbc.update(
        "DELETE FROM lab_reservation "
            + "WHERE equipment_id IN "
            + "(SELECT equipment_id FROM lab_equipment "
        + "WHERE code IN ('R001','R002','R003','R004','R005','R006'))");
    jdbc.update(
        "DELETE FROM lab_equipment "
        + "WHERE code IN ('R001','R002','R003','R004','R005','R006')");
    Long userId =
        jdbc.query(
            "SELECT user_id FROM sys_user "
                + "WHERE user_name IN ('reservation_user','reservation_admin')",
            rs -> {
              java.util.ArrayList<Long> ids = new java.util.ArrayList<>();
              while (rs.next()) ids.add(rs.getLong("user_id"));
              return ids.isEmpty() ? null : ids.get(0);
            });
    if (userId != null) {
      jdbc.update(
          "DELETE FROM auth_session "
              + "WHERE user_id IN "
              + "(SELECT user_id FROM sys_user "
              + "WHERE user_name IN ('reservation_user','reservation_admin'))");
      jdbc.update(
          "DELETE FROM sys_user "
              + "WHERE user_name IN ('reservation_user','reservation_admin')");
    }
  }

  private long createEquipment(String code, String status) {
    jdbc.update(
        "INSERT INTO lab_equipment(code,name,location,description,status) "
            + "VALUES (?,?,?,?,?)",
        code,
        "显微镜",
        "A101",
        "测试设备",
        status);
    return jdbc.queryForObject(
        "SELECT equipment_id FROM lab_equipment WHERE code=?", Long.class, code);
  }

  private ResultActions submit(long equipmentId, String slotStart, String purpose)
      throws Exception {
    return mvc.perform(
            post("/lab/reservations")
                .header("Authorization", userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    json.writeValueAsBytes(
                        Map.of(
                            "equipmentId", equipmentId,
                            "slotStart", slotStart,
                            "purpose", purpose))))
        ;
  }

  private ResultActions cancel(long reservationId) throws Exception {
    return cancel(reservationId, userToken);
  }

  private ResultActions cancel(long reservationId, String token) throws Exception {
    return mvc.perform(
        post("/lab/reservations/{reservationId}/cancel", reservationId)
            .header("Authorization", token));
  }

  private long insertReservation(
      String userName,
      long equipmentId,
      String slotStart,
      String slotEnd,
      String purpose,
      String status) {
    long userId =
        jdbc.queryForObject(
            "SELECT user_id FROM sys_user WHERE user_name=?", Long.class, userName);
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
        "SELECT MAX(reservation_id) FROM lab_reservation "
            + "WHERE user_id=? AND equipment_id=?",
        Long.class,
        userId,
        equipmentId);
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

  private Timestamp cancelledAt(long reservationId) {
    return jdbc.queryForObject(
        "SELECT cancelled_at FROM lab_reservation WHERE reservation_id=?",
        (rs, rowNum) ->
            rs.getTimestamp(
                "cancelled_at", Calendar.getInstance(TimeZone.getTimeZone("UTC"))),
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
  void createsReservationAndReturnsUtcTimes() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");

    MvcResult result =
        submit(equipmentId, "2030-05-02T00:30:00Z", "  电镜测试  ")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.status").value("PENDING"))
            .andExpect(jsonPath("$.data.purpose").value("电镜测试"))
            .andExpect(jsonPath("$.data.slotEnd").value("2030-05-02T01:00:00Z"))
            .andReturn();

    assertThat(result.getResponse().getContentAsString()).contains("reservationId");
  }

  @Test
  void rejectsPurposePastSlotInvalidSlotAndMaintenance() throws Exception {
    long equipmentId = createEquipment("R002", "AVAILABLE");

    submit(equipmentId, "2030-05-02T00:30:00Z", "   ")
        .andExpect(status().isBadRequest());
    submit(equipmentId, "2030-05-02T00:30:00Z", "x".repeat(201))
        .andExpect(status().isBadRequest());
    submit(equipmentId, "2030-05-01T00:30:00Z", "测试")
        .andExpect(status().isBadRequest());
    submit(equipmentId, "2030-05-02T00:45:00Z", "测试")
        .andExpect(status().isBadRequest());

    long maintenanceId = createEquipment("R003", "MAINTENANCE");
    submit(maintenanceId, "2030-05-02T00:30:00Z", "测试")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.bizCode").value("EQUIPMENT_UNAVAILABLE"));

    submit(999999, "2030-05-02T00:30:00Z", "测试")
        .andExpect(status().isNotFound());
    submit(equipmentId, "2030-05-08T00:30:00Z", "测试")
        .andExpect(status().isBadRequest());
  }

  @Test
  void rejectsAdminSubmissionAndPastOccupiedSlotBeforeConflict() throws Exception {
    long equipmentId = createEquipment("R006", "AVAILABLE");
    submit(equipmentId, "2030-05-02T00:30:00Z", "普通预约")
        .andExpect(status().isOk());

    mvc.perform(
            post("/lab/reservations")
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    json.writeValueAsBytes(
                        Map.of(
                            "equipmentId", equipmentId,
                            "slotStart", "2030-05-02T01:00:00Z",
                            "purpose", "管理员预约"))))
        .andExpect(status().isForbidden());

    jdbc.update(
        "UPDATE lab_reservation SET slot_start=? "
            + "WHERE equipment_id=? AND status='PENDING'",
        java.sql.Timestamp.valueOf("2030-05-01 00:30:00"),
        equipmentId);
    submit(equipmentId, "2030-05-01T00:30:00Z", "过去时段")
        .andExpect(status().isBadRequest());
  }

  @Test
  void rejectsDuplicateActiveOccupation() throws Exception {
    long equipmentId = createEquipment("R004", "AVAILABLE");
    String slot = "2030-05-02T00:30:00Z";

    submit(equipmentId, slot, "第一次")
        .andExpect(status().isOk());
    submit(equipmentId, slot, "第二次")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.bizCode").value("SLOT_CONFLICT"));
  }

  @Test
  void tenConcurrentRequestsLeaveOneReservation() throws Exception {
    long equipmentId = createEquipment("R005", "AVAILABLE");
    String slot = "2030-05-02T00:30:00Z";
    ExecutorService pool = Executors.newFixedThreadPool(10);
    try {
      for (int round = 0; round < 20; round++) {
        final int roundNumber = round;
        jdbc.update(
            "DELETE FROM lab_reservation WHERE equipment_id=?", equipmentId);
        CountDownLatch ready = new CountDownLatch(10);
        CountDownLatch start = new CountDownLatch(1);
        ArrayList<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
          int index = i;
          futures.add(
              pool.submit(
                  () -> {
                    ready.countDown();
                    start.await();
                    MvcResult response =
                        submit(equipmentId, slot, "并发" + roundNumber + "-" + index).andReturn();
                    return response.getResponse().getStatus();
                  }));
        }
        ready.await();
        start.countDown();

        int success = 0;
        int conflict = 0;
        for (Future<Integer> future : futures) {
          int status = future.get();
          if (status == 200) {
            success++;
          } else if (status == 409) {
            conflict++;
          }
        }
        assertThat(success)
            .withFailMessage("第%d轮成功次数不为1", round + 1)
            .isEqualTo(1);
        assertThat(conflict)
            .withFailMessage("第%d轮冲突次数不为9", round + 1)
            .isEqualTo(9);

        Integer activeCount =
            jdbc.queryForObject(
                "SELECT COUNT(*) FROM lab_reservation "
                    + "WHERE equipment_id=? AND active_slot IS NOT NULL",
                Integer.class,
                equipmentId);
        assertThat(activeCount)
            .withFailMessage("第%d轮有效占用数不为1", round + 1)
            .isEqualTo(1);
      }
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void mineReturnsOnlyOwnReservationsWithStableOrdering() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long adminEquipmentId = createEquipment("R002", "AVAILABLE");
    long first =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "较早预约",
            "PENDING");
    long second =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-03T00:30:00Z",
            "2030-05-03T01:00:00Z",
            "同时段批准预约",
            "APPROVED");
    long third =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-03T00:30:00Z",
            "2030-05-03T01:00:00Z",
            "同时段取消预约",
            "CANCELLED");
    long adminReservation =
        insertReservation(
            "reservation_admin",
            adminEquipmentId,
            "2030-05-04T00:30:00Z",
            "2030-05-04T01:00:00Z",
            "管理员本人预约",
            "PENDING");

    mvc.perform(get("/lab/reservations/mine").header("Authorization", userToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.length()").value(3))
        .andExpect(jsonPath("$.data[0].length()").value(7))
        .andExpect(jsonPath("$.data[1].length()").value(7))
        .andExpect(jsonPath("$.data[2].length()").value(7))
        .andExpect(jsonPath("$.data[0].reservationId").value(third))
        .andExpect(jsonPath("$.data[1].reservationId").value(second))
        .andExpect(jsonPath("$.data[2].reservationId").value(first))
        .andExpect(jsonPath("$.data[2].slotStart").value("2030-05-02T00:30:00Z"))
        .andExpect(jsonPath("$.data[2].slotEnd").value("2030-05-02T01:00:00Z"));

    mvc.perform(get("/lab/reservations/mine").header("Authorization", adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].reservationId").value(adminReservation))
        .andExpect(jsonPath("$.data[0].applicantName").value("预约管理员"));
  }

  @Test
  void detailEnforcesOwnershipAndAllowsAdminAccess() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long ownReservation =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "本人详情",
            "PENDING");
    long otherReservation =
        insertReservation(
            "reservation_admin",
            equipmentId,
            "2030-05-03T00:30:00Z",
            "2030-05-03T01:00:00Z",
            "他人详情",
            "PENDING");

    mvc.perform(
            get("/lab/reservations/{reservationId}", ownReservation)
                .header("Authorization", userToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(7))
        .andExpect(jsonPath("$.data.reservationId").value(ownReservation))
        .andExpect(jsonPath("$.data.equipmentName").value("显微镜"))
        .andExpect(jsonPath("$.data.applicantName").value("预约用户"))
        .andExpect(jsonPath("$.data.slotStart").value("2030-05-02T00:30:00Z"))
        .andExpect(jsonPath("$.data.slotEnd").value("2030-05-02T01:00:00Z"))
        .andExpect(jsonPath("$.data.purpose").value("本人详情"))
        .andExpect(jsonPath("$.data.status").value("PENDING"));

    MvcResult forbiddenOwnership =
        mvc.perform(
                get("/lab/reservations/{reservationId}", otherReservation)
                    .header("Authorization", userToken))
            .andExpect(status().isNotFound())
            .andReturn();
    MvcResult missing =
        mvc.perform(
                get("/lab/reservations/{reservationId}", 999999)
                    .header("Authorization", userToken))
            .andExpect(status().isNotFound())
            .andReturn();
    assertThat(forbiddenOwnership.getResponse().getContentAsString())
        .isEqualTo(missing.getResponse().getContentAsString());

    mvc.perform(
            get("/lab/reservations/{reservationId}", ownReservation)
                .header("Authorization", adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(7))
        .andExpect(jsonPath("$.data.reservationId").value(ownReservation))
        .andExpect(jsonPath("$.data.applicantName").value("预约用户"));
    mvc.perform(
            get("/lab/reservations/{reservationId}", 999999)
                .header("Authorization", adminToken))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.msg").value("预约不存在"));
  }

  @Test
  void mineReturnsEmptyArrayWhenUserHasNoReservations() throws Exception {
    mvc.perform(get("/lab/reservations/mine").header("Authorization", userToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.length()").value(0));
    mvc.perform(get("/lab/reservations/mine").header("Authorization", adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.length()").value(0));
  }

  @Test
  void anonymousReservationQueriesReturnUnauthorized() throws Exception {
    mvc.perform(get("/lab/reservations/mine")).andExpect(status().isUnauthorized());
    mvc.perform(get("/lab/reservations/{reservationId}", 1))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void minePersistsExpiredPendingAndReleasesActiveSlots() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T01:00:00Z",
            "2030-05-01T01:30:00Z",
            "开始时间边界过期",
            "PENDING");
    long pastReservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T00:00:00Z",
            "2030-05-01T00:30:00Z",
            "已开始预约过期",
            "PENDING");
    Timestamp activeSlotBefore = activeSlot(reservationId);

    mvc.perform(get("/lab/reservations/mine").header("Authorization", userToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(2))
        .andExpect(jsonPath("$.data[0].status").value("EXPIRED"))
        .andExpect(jsonPath("$.data[0].slotStart").value("2030-05-01T01:00:00Z"))
        .andExpect(jsonPath("$.data[0].slotEnd").value("2030-05-01T01:30:00Z"))
        .andExpect(jsonPath("$.data[1].status").value("EXPIRED"));

    assertThat(reservationStatus(reservationId)).isEqualTo("EXPIRED");
    assertThat(reservationStatus(pastReservationId)).isEqualTo("EXPIRED");
    assertThat(activeSlotBefore).isNotNull();
    assertThat(activeSlot(reservationId)).isNull();
    assertThat(activeSlot(pastReservationId)).isNull();
  }

  @Test
  void detailPersistsExpiredPendingAndReleasesActiveSlot() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T00:00:00Z",
            "2030-05-01T00:30:00Z",
            "详情过期兜底",
            "PENDING");

    mvc.perform(
            get("/lab/reservations/{reservationId}", reservationId)
                .header("Authorization", userToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("EXPIRED"));

    assertThat(reservationStatus(reservationId)).isEqualTo("EXPIRED");
    assertThat(activeSlot(reservationId)).isNull();
  }

  @Test
  void startedApprovedAndCancelledStatusesAreNotProjected() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long approvedId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T00:00:00Z",
            "2030-05-01T00:30:00Z",
            "已开始批准预约",
            "APPROVED");
    long cancelledId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T00:00:00Z",
            "2030-05-01T00:30:00Z",
            "已取消预约",
            "CANCELLED");

    mvc.perform(get("/lab/reservations/mine").header("Authorization", userToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].reservationId").value(cancelledId))
        .andExpect(jsonPath("$.data[0].status").value("CANCELLED"))
        .andExpect(jsonPath("$.data[1].reservationId").value(approvedId))
        .andExpect(jsonPath("$.data[1].status").value("APPROVED"));
    mvc.perform(
            get("/lab/reservations/{reservationId}", approvedId)
                .header("Authorization", userToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("APPROVED"));

    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM lab_reservation WHERE reservation_id=?",
                String.class,
                approvedId))
        .isEqualTo("APPROVED");
    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM lab_reservation WHERE reservation_id=?",
                String.class,
                cancelledId))
        .isEqualTo("CANCELLED");
  }

  @Test
  void schedulerBatchExpiresOnlyDuePendingReservations() {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long futurePending =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-02T00:00:00Z",
            "2030-05-02T00:30:00Z",
            "未开始待审批",
            "PENDING");
    long boundaryPending =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T01:00:00Z",
            "2030-05-01T01:30:00Z",
            "边界待审批",
            "PENDING");
    long pastPending =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T00:00:00Z",
            "2030-05-01T00:30:00Z",
            "已到期待审批",
            "PENDING");
    long approved =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-04-30T23:00:00Z",
            "2030-04-30T23:30:00Z",
            "已批准不过期",
            "APPROVED");
    long cancelled =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-04-30T22:00:00Z",
            "2030-04-30T22:30:00Z",
            "已取消不处理",
            "CANCELLED");
    long rejected =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-04-30T21:00:00Z",
            "2030-04-30T21:30:00Z",
            "已驳回不处理",
            "REJECTED");
    long expired =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-04-30T20:00:00Z",
            "2030-04-30T20:30:00Z",
            "已过期不重复处理",
            "EXPIRED");

    expirationScheduler.expireDueReservations();

    assertThat(reservationStatus(futurePending)).isEqualTo("PENDING");
    assertThat(activeSlot(futurePending)).isNotNull();
    assertThat(reservationStatus(boundaryPending)).isEqualTo("EXPIRED");
    assertThat(activeSlot(boundaryPending)).isNull();
    assertThat(reservationStatus(pastPending)).isEqualTo("EXPIRED");
    assertThat(activeSlot(pastPending)).isNull();
    assertThat(reservationStatus(approved)).isEqualTo("APPROVED");
    assertThat(activeSlot(approved)).isNotNull();
    assertThat(reservationStatus(cancelled)).isEqualTo("CANCELLED");
    assertThat(reservationStatus(rejected)).isEqualTo("REJECTED");
    assertThat(reservationStatus(expired)).isEqualTo("EXPIRED");
  }

  @Test
  void schedulerProcessesAtMostOneHundredReservationsPerBatch() {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    ArrayList<Long> reservationIds = new ArrayList<>();
    Instant firstSlot = Instant.parse("2030-01-01T00:00:00Z");
    for (int i = 0; i < 101; i++) {
      Instant slotStart = firstSlot.plusSeconds(i * 1800L);
      reservationIds.add(
          insertReservation(
              "reservation_user",
              equipmentId,
              slotStart.toString(),
              slotStart.plusSeconds(1800).toString(),
              "批量过期边界",
              "PENDING"));
    }

    expirationScheduler.expireDueReservations();

    for (int i = 0; i < 100; i++) {
      assertThat(reservationStatus(reservationIds.get(i))).isEqualTo("EXPIRED");
      assertThat(activeSlot(reservationIds.get(i))).isNull();
    }
    long remainingId = reservationIds.get(100);
    assertThat(reservationStatus(remainingId)).isEqualTo("PENDING");
    assertThat(activeSlot(remainingId)).isNotNull();

    expirationScheduler.expireDueReservations();

    assertThat(reservationStatus(remainingId)).isEqualTo("EXPIRED");
    assertThat(activeSlot(remainingId)).isNull();
  }

  @Test
  void expirationDoesNotOverwriteConcurrentApproval() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T00:00:00Z",
            "2030-05-01T00:30:00Z",
            "并发审批与过期",
            "PENDING");
    CountDownLatch equipmentLocked = new CountDownLatch(1);
    CountDownLatch expirationLockAttempt = new CountDownLatch(1);
    CountDownLatch continueApproval = new CountDownLatch(1);
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      Future<Integer> approval =
          pool.submit(
              () ->
                  transactions.execute(
                      transactionStatus -> {
                        reservations.lockEquipment(equipmentId);
                        equipmentLocked.countDown();
                        awaitLatch(continueApproval);
                        reservations.lockExpirationById(reservationId);
                        return jdbc.update(
                            "UPDATE lab_reservation SET status='APPROVED' "
                                + "WHERE reservation_id=? AND status='PENDING'",
                            reservationId);
                      }));
      equipmentLocked.await();
      doAnswer(
              invocation -> {
                expirationLockAttempt.countDown();
                return invocation.callRealMethod();
              })
          .when(reservations)
          .lockEquipment(equipmentId);
      Future<Integer> expiration =
          pool.submit(() -> expirationService.expireReservation(reservationId, equipmentId));
      expirationLockAttempt.await();
      continueApproval.countDown();

      assertThat(approval.get()).isEqualTo(1);
      assertThat(expiration.get()).isZero();
      assertThat(reservationStatus(reservationId)).isEqualTo("APPROVED");
      assertThat(activeSlot(reservationId)).isNotNull();
    } finally {
      continueApproval.countDown();
      pool.shutdownNow();
    }
  }

  @Test
  void zeroConditionalUpdateRereadsFinalState() {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T00:00:00Z",
            "2030-05-01T00:30:00Z",
            "条件更新未命中",
            "PENDING");
    doReturn(0).when(reservations).expirePending(anyLong(), any(Instant.class));

    int expired = expirationService.expireReservation(reservationId, equipmentId);

    assertThat(expired).isZero();
    verify(reservations).findExpirationById(reservationId);
    assertThat(reservationStatus(reservationId)).isEqualTo("PENDING");
  }

  @Test
  void expirationLocksMultipleDevicesAndReservationsInStableOrder() {
    long firstEquipment = createEquipment("R001", "AVAILABLE");
    long secondEquipment = createEquipment("R002", "AVAILABLE");
    long secondEquipmentFirst =
        insertReservation(
            "reservation_user",
            secondEquipment,
            "2030-05-01T00:00:00Z",
            "2030-05-01T00:30:00Z",
            "第二设备第一预约",
            "PENDING");
    long firstEquipmentReservation =
        insertReservation(
            "reservation_user",
            firstEquipment,
            "2030-05-01T00:00:00Z",
            "2030-05-01T00:30:00Z",
            "第一设备预约",
            "PENDING");
    long secondEquipmentSecond =
        insertReservation(
            "reservation_user",
            secondEquipment,
            "2030-05-01T00:30:00Z",
            "2030-05-01T01:00:00Z",
            "第二设备第二预约",
            "PENDING");
    ArrayList<ReservationRepository.ExpirationCandidate> candidates = new ArrayList<>();
    candidates.add(
        new ReservationRepository.ExpirationCandidate(
            secondEquipmentSecond, secondEquipment));
    candidates.add(
        new ReservationRepository.ExpirationCandidate(firstEquipmentReservation, firstEquipment));
    candidates.add(
        new ReservationRepository.ExpirationCandidate(secondEquipmentFirst, secondEquipment));

    expirationTransactions.expireBatch(candidates);

    InOrder locks = inOrder(reservations);
    locks.verify(reservations).lockEquipment(firstEquipment);
    locks.verify(reservations).lockEquipment(secondEquipment);
    locks.verify(reservations).lockExpirationById(firstEquipmentReservation);
    locks.verify(reservations).lockExpirationById(secondEquipmentFirst);
    locks.verify(reservations).lockExpirationById(secondEquipmentSecond);
  }

  @Test
  void deadlockRollsBackFirstTransactionBeforeRetry() {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T00:00:00Z",
            "2030-05-01T00:30:00Z",
            "死锁后重试",
            "PENDING");
    CannotAcquireLockException deadlock =
        new CannotAcquireLockException(
            "deadlock", new SQLException("deadlock", "40001", 1213));
    doAnswer(
            invocation -> {
              jdbc.update(
                  "UPDATE lab_reservation SET purpose='第一次事务临时修改' "
                      + "WHERE reservation_id=?",
                  reservationId);
              throw deadlock;
            })
        .doCallRealMethod()
        .when(reservations)
        .expirePending(anyLong(), any(Instant.class));

    int expired = expirationService.expireReservation(reservationId, equipmentId);

    assertThat(expired).isEqualTo(1);
    verify(expirationTransactions, times(2)).expireBatch(anyList());
    verify(reservations, times(2)).expirePending(anyLong(), any(Instant.class));
    assertThat(reservationStatus(reservationId)).isEqualTo("EXPIRED");
    assertThat(
            jdbc.queryForObject(
                "SELECT purpose FROM lab_reservation WHERE reservation_id=?",
                String.class,
                reservationId))
        .isEqualTo("死锁后重试");
  }

  @Test
  void secondDeadlockIsNotRetriedAgain() {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T00:00:00Z",
            "2030-05-01T00:30:00Z",
            "第二次死锁停止",
            "PENDING");
    CannotAcquireLockException deadlock =
        new CannotAcquireLockException(
            "deadlock", new SQLException("deadlock", "40001", 1213));
    doThrow(deadlock).when(expirationTransactions).expireBatch(anyList());

    assertThatThrownBy(() -> expirationService.expireReservation(reservationId, equipmentId))
        .isSameAs(deadlock);
    verify(expirationTransactions, times(2)).expireBatch(anyList());
    assertThat(reservationStatus(reservationId)).isEqualTo("PENDING");
  }

  @Test
  void cancelRejectsNonPositiveReservationIds() throws Exception {
    cancel(0).andExpect(status().isBadRequest());
    cancel(-1).andExpect(status().isBadRequest());
  }

  @Test
  void anonymousAndDisabledUserCancellationReturnUnauthorized() throws Exception {
    mvc.perform(post("/lab/reservations/{reservationId}/cancel", 999999))
        .andExpect(status().isUnauthorized());
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "停用账号不能取消",
            "PENDING");
    jdbc.update("UPDATE sys_user SET status='1' WHERE user_name='reservation_user'");

    cancel(reservationId).andExpect(status().isUnauthorized());

    assertThat(reservationStatus(reservationId)).isEqualTo("PENDING");
    assertThat(cancelledAt(reservationId)).isNull();
  }

  @Test
  void cancelsFuturePendingAndReleasesActiveSlot() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "取消未开始待审批预约",
            "PENDING");

    cancel(reservationId)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.reservationId").value(reservationId))
        .andExpect(jsonPath("$.data.status").value("CANCELLED"));

    assertThat(reservationStatus(reservationId)).isEqualTo("CANCELLED");
    assertThat(cancelledAt(reservationId).toInstant())
        .isEqualTo(Instant.parse("2030-05-01T01:00:00Z"));
    assertThat(activeSlot(reservationId)).isNull();
  }

  @Test
  void cancelsFutureApprovedAndReleasesActiveSlot() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "取消未开始已审批预约",
            "APPROVED");

    cancel(reservationId)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("CANCELLED"));

    assertThat(reservationStatus(reservationId)).isEqualTo("CANCELLED");
    assertThat(cancelledAt(reservationId).toInstant())
        .isEqualTo(Instant.parse("2030-05-01T01:00:00Z"));
    assertThat(activeSlot(reservationId)).isNull();
  }

  @Test
  void cancelEnforcesOwnershipAdminRoleAndExistence() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_admin",
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "他人预约",
            "PENDING");

    cancel(reservationId)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.msg").value("预约不存在"));
    cancel(reservationId, adminToken).andExpect(status().isForbidden());
    cancel(999999).andExpect(status().isNotFound());

    assertThat(reservationStatus(reservationId)).isEqualTo("PENDING");
    assertThat(cancelledAt(reservationId)).isNull();
  }

  @Test
  void repeatedCancellationIsIdempotentAndPreservesCancelledAt() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "重复取消",
            "PENDING");
    cancel(reservationId).andExpect(status().isOk());
    Timestamp firstCancelledAt = cancelledAt(reservationId);

    cancel(reservationId)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("CANCELLED"));

    assertThat(cancelledAt(reservationId)).isEqualTo(firstCancelledAt);
    verify(reservations, times(1))
        .cancel(anyLong(), any(String.class), any(Instant.class));
  }

  @Test
  void rejectedAndExpiredReservationsCannotBeCancelled() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long rejected =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "已驳回不能取消",
            "REJECTED");
    long expired =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T00:00:00Z",
            "2030-05-01T00:30:00Z",
            "已过期不能取消",
            "EXPIRED");

    cancel(rejected)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.bizCode").doesNotExist());
    cancel(expired)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.bizCode").doesNotExist());

    assertThat(reservationStatus(rejected)).isEqualTo("REJECTED");
    assertThat(reservationStatus(expired)).isEqualTo("EXPIRED");
    assertThat(cancelledAt(rejected)).isNull();
    assertThat(cancelledAt(expired)).isNull();
  }

  @Test
  void startedPendingIsPersistedExpiredBeforeConflictResponse() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T00:30:00Z",
            "2030-05-01T01:00:00Z",
            "开始后才能过期",
            "PENDING");

    cancel(reservationId)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.bizCode").doesNotExist());

    assertThat(reservationStatus(reservationId)).isEqualTo("EXPIRED");
    assertThat(activeSlot(reservationId)).isNull();
    assertThat(cancelledAt(reservationId)).isNull();
  }

  @Test
  void startedApprovedRemainsApprovedAndReturnsStartedConflict() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T00:30:00Z",
            "2030-05-01T01:00:00Z",
            "已开始审批预约不能取消",
            "APPROVED");

    cancel(reservationId)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.bizCode").value("STARTED_CONFLICT"));

    assertThat(reservationStatus(reservationId)).isEqualTo("APPROVED");
    assertThat(activeSlot(reservationId)).isNotNull();
    assertThat(cancelledAt(reservationId)).isNull();
  }

  @Test
  void cancellationLocksEquipmentBeforeReservationAndUsesConditionalUpdate() {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "取消锁顺序",
            "PENDING");

    var result = reservationService.cancel(userId("reservation_user"), reservationId);

    assertThat(result.status()).isEqualTo("CANCELLED");
    InOrder locks = inOrder(reservations);
    locks.verify(reservations).lockEquipment(equipmentId);
    locks.verify(reservations).lockCancellationById(reservationId);
    locks
        .verify(reservations)
        .cancel(reservationId, "PENDING", Instant.parse("2030-05-01T01:00:00Z"));
  }

  @Test
  void zeroCancellationUpdateRereadsFinalStateWithoutOverwriting() {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "取消条件更新未命中",
            "PENDING");
    doReturn(0)
        .when(reservations)
        .cancel(anyLong(), any(String.class), any(Instant.class));

    assertThatThrownBy(() -> reservationService.cancel(userId("reservation_user"), reservationId))
        .isInstanceOf(ApiException.class)
        .satisfies(
            exception -> assertThat(((ApiException) exception).getCode()).isEqualTo(409));

    verify(reservations, times(2)).findCancellationById(reservationId);
    assertThat(reservationStatus(reservationId)).isEqualTo("PENDING");
    assertThat(cancelledAt(reservationId)).isNull();
  }

  @Test
  void concurrentCancellationTransitionsOnlyOnce() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "并发取消",
            "PENDING");
    int requestCount = 6;
    CountDownLatch ready = new CountDownLatch(requestCount);
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService pool = Executors.newFixedThreadPool(requestCount);
    List<Future<MvcResult>> results = new ArrayList<>();
    try {
      for (int i = 0; i < requestCount; i++) {
        results.add(
            pool.submit(
                () -> {
                  ready.countDown();
                  awaitLatch(start);
                  return mvc.perform(
                          post("/lab/reservations/{reservationId}/cancel", reservationId)
                              .header("Authorization", userToken))
                      .andReturn();
                }));
      }
      ready.await();
      start.countDown();

      for (Future<MvcResult> result : results) {
        assertThat(result.get().getResponse().getStatus()).isEqualTo(200);
      }
      verify(reservations, times(1))
          .cancel(anyLong(), any(String.class), any(Instant.class));
      assertThat(reservationStatus(reservationId)).isEqualTo("CANCELLED");
      assertThat(activeSlot(reservationId)).isNull();
    } finally {
      start.countDown();
      pool.shutdownNow();
    }
  }

  @Test
  void cancellationAndExpirationRaceLeavesExpiredState() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-01T00:30:00Z",
            "2030-05-01T01:00:00Z",
            "取消与过期竞争",
            "PENDING");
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
      Future<ApiException> cancellation =
          pool.submit(
              () -> {
                try {
                  reservationService.cancel(userId("reservation_user"), reservationId);
                  return null;
                } catch (ApiException exception) {
                  return exception;
                }
              });
      Future<Integer> expiration =
          pool.submit(() -> expirationService.expireReservation(reservationId, equipmentId));

      ApiException conflict = cancellation.get();
      assertThat(conflict).isNotNull();
      assertThat(conflict.getCode()).isEqualTo(409);
      assertThat(expiration.get()).isIn(0, 1);
      assertThat(reservationStatus(reservationId)).isEqualTo("EXPIRED");
      assertThat(activeSlot(reservationId)).isNull();
      assertThat(cancelledAt(reservationId)).isNull();
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void cancelledSlotCanBeReservedAgain() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    String slotStart = "2030-05-02T00:30:00Z";
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            slotStart,
            "2030-05-02T01:00:00Z",
            "取消后释放时段",
            "PENDING");
    cancel(reservationId).andExpect(status().isOk());

    submit(equipmentId, slotStart, "取消后重新预约")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("PENDING"));

    assertThat(reservationStatus(reservationId)).isEqualTo("CANCELLED");
    assertThat(activeSlot(reservationId)).isNull();
  }

  @Test
  void cancellationDeadlockRollsBackFirstTransactionBeforeRetry() {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "取消死锁后重试",
            "PENDING");
    CannotAcquireLockException deadlock =
        new CannotAcquireLockException(
            "deadlock", new SQLException("deadlock", "40001", 1213));
    doAnswer(
            invocation -> {
              jdbc.update(
                  "UPDATE lab_reservation SET purpose='取消第一次事务临时修改' "
                      + "WHERE reservation_id=?",
                  reservationId);
              throw deadlock;
            })
        .doCallRealMethod()
        .when(reservations)
        .cancel(anyLong(), any(String.class), any(Instant.class));

    var result = reservationService.cancel(userId("reservation_user"), reservationId);

    assertThat(result.status()).isEqualTo("CANCELLED");
    verify(cancellationTransactions, times(2)).cancel(anyLong(), anyLong(), anyLong());
    verify(reservations, times(2))
        .cancel(anyLong(), any(String.class), any(Instant.class));
    assertThat(
            jdbc.queryForObject(
                "SELECT purpose FROM lab_reservation WHERE reservation_id=?",
                String.class,
                reservationId))
        .isEqualTo("取消死锁后重试");
    assertThat(reservationStatus(reservationId)).isEqualTo("CANCELLED");
  }

  @Test
  void secondCancellationDeadlockIsNotRetriedAgain() {
    long equipmentId = createEquipment("R001", "AVAILABLE");
    long reservationId =
        insertReservation(
            "reservation_user",
            equipmentId,
            "2030-05-02T00:30:00Z",
            "2030-05-02T01:00:00Z",
            "取消第二次死锁停止",
            "PENDING");
    CannotAcquireLockException deadlock =
        new CannotAcquireLockException(
            "deadlock", new SQLException("deadlock", "40001", 1213));
    doThrow(deadlock).when(cancellationTransactions).cancel(anyLong(), anyLong(), anyLong());

    assertThatThrownBy(() -> reservationService.cancel(userId("reservation_user"), reservationId))
        .isSameAs(deadlock);

    verify(cancellationTransactions, times(2)).cancel(anyLong(), anyLong(), anyLong());
    assertThat(reservationStatus(reservationId)).isEqualTo("PENDING");
    assertThat(activeSlot(reservationId)).isNotNull();
    assertThat(cancelledAt(reservationId)).isNull();
  }

  @Test
  void rejectsShanghaiBeforeEightAndAtTwenty() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");

    // 上海07:30 应拒绝
    submit(equipmentId, "2030-05-06T23:30:00Z", "早于08:00")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.msg").value("预约开始时间必须在上海时间08:00～20:00之间"));

    // 上海20:00 应拒绝（结束时间会到20:30）
    submit(equipmentId, "2030-05-07T12:00:00Z", "等于20:00")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.msg").value("预约开始时间必须在上海时间08:00～20:00之间"));

    // 确认没有产生预约记录
    Integer count =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM lab_reservation WHERE equipment_id=?",
            Integer.class,
            equipmentId);
    assertThat(count).isEqualTo(0);
  }

  @Test
  void acceptsShanghaiAtEightAndAtNineteenThirty() throws Exception {
    long equipmentId = createEquipment("R001", "AVAILABLE");

    // 上海08:00 应成功，结束时间08:30
    submit(equipmentId, "2030-05-07T00:00:00Z", "刚好08:00")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("PENDING"))
        .andExpect(jsonPath("$.data.slotStart").value("2030-05-07T00:00:00Z"))
        .andExpect(jsonPath("$.data.slotEnd").value("2030-05-07T00:30:00Z"));

    long second = createEquipment("R002", "AVAILABLE");
    // 上海19:30 应成功，结束时间20:00
    submit(second, "2030-05-07T11:30:00Z", "刚好19:30")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.slotStart").value("2030-05-07T11:30:00Z"))
        .andExpect(jsonPath("$.data.slotEnd").value("2030-05-07T12:00:00Z"));
  }
}
