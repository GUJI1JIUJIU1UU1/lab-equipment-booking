package com.lab.share.auth.reservation;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.exception.ApiException;
import com.lab.share.auth.repository.UserRepository;
import com.lab.share.auth.security.TokenService;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

/** Opt-in evidence collection on a fresh, loopback-only disposable MySQL schema. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "NFR_MYSQL_ENABLED", matches = "true")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class NonFunctionalMySqlTest {
  static final Instant BASE = Instant.parse("2030-05-01T01:00:00Z");
  static final Instant SLOT = Instant.parse("2030-05-01T02:00:00Z");
  static final AtomicReference<Instant> NOW = new AtomicReference<>(BASE);
  static final String QUERY = "connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&preserveInstants=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true";

  @TestConfiguration
  static class TimeConfiguration {
    @Bean @Primary Clock nfrClock() {
      return new Clock() {
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return NOW.get(); }
      };
    }
  }

  @DynamicPropertySource
  static void isolatedDatabase(DynamicPropertyRegistry properties) throws Exception {
    String url = Objects.requireNonNull(System.getenv("NFR_MYSQL_URL"), "Explicit isolated URL required");
    URI uri = URI.create(url.substring("jdbc:".length()));
    if (!url.startsWith("jdbc:mysql://") || !"127.0.0.1".equals(uri.getHost())
        || uri.getPort() < 1024 || uri.getUserInfo() != null || uri.getFragment() != null
        || !uri.getPath().matches("/nfr_verify_[0-9_]+") || !QUERY.equals(uri.getQuery())) {
      throw new IllegalStateException("Refusing non-isolated NFR database");
    }
    try (Connection c = DriverManager.getConnection(url, "root", "");
         Statement s = c.createStatement();
         ResultSet r = s.executeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()")) {
      r.next();
      if (r.getInt(1) != 0) throw new IllegalStateException("NFR schema must be new and empty");
    }
    properties.add("spring.datasource.url", () -> url);
    properties.add("spring.datasource.username", () -> "root");
    properties.add("spring.datasource.password", () -> "");
    properties.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
    properties.add("spring.datasource.hikari.maximum-pool-size", () -> 20);
    properties.add("lab.jwt-secret", () -> "isolated-nfr-test-signing-key-not-for-production-123456789");
    properties.add("lab.admin.username", () -> "");
    properties.add("lab.admin.password", () -> "");
    properties.add("logging.level.root", () -> "WARN");
  }

  @Autowired JdbcTemplate jdbc;
  @Autowired UserRepository users;
  @Autowired TokenService tokens;
  @Autowired ReservationService reservations;
  @Autowired ReservationExpirationService expiration;
  @Autowired TransactionTemplate transactions;
  @Autowired ObjectMapper json;
  @LocalServerPort int port;
  Path output;
  long userId;
  String userToken, adminToken;
  final HttpClient client = newClient();

  static HttpClient newClient() {
    return HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
        .connectTimeout(Duration.ofSeconds(10)).build();
  }

  @BeforeAll void prepareOutput() throws Exception {
    output = Path.of(Objects.requireNonNull(System.getenv("NFR_OUTPUT_DIR")));
    Files.createDirectories(output);
    assertThat(Files.exists(output.resolve("observations.jsonl"))).isFalse();
    var machine = new LinkedHashMap<String, Object>();
    machine.put("recordedAt", Instant.now().toString());
    machine.put("java", System.getProperty("java.version"));
    machine.put("os", System.getProperty("os.name") + " " + System.getProperty("os.version"));
    machine.put("arch", System.getProperty("os.arch"));
    machine.put("logicalProcessors", Runtime.getRuntime().availableProcessors());
    machine.put("mysql", jdbc.queryForObject("SELECT VERSION()", String.class));
    machine.put("syntheticBusinessClock", BASE.toString());
    machine.put("databaseEngine", jdbc.queryForObject("SELECT ENGINE FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='lab_reservation'", String.class));
    save("environment.json", machine);
  }

  @BeforeEach void resetSyntheticFixture() {
    jdbc.update("DELETE FROM lab_usage");
    jdbc.update("DELETE FROM lab_reservation");
    jdbc.update("DELETE FROM lab_equipment");
    jdbc.update("DELETE FROM auth_session");
    jdbc.update("DELETE FROM sys_user");
    NOW.set(BASE);
    User user = account("nfr_user", "user");
    userId = user.getUserId();
    userToken = tokens.issue(user);
    adminToken = tokens.issue(account("nfr_admin", "admin"));
    equipment(1);
  }

  User account(String name, String role) {
    User user = new User();
    user.setUserName(name); user.setNickName(name); user.setRole(role);
    user.setPassword("synthetic-not-a-login-password");
    return users.saveAndFlush(user);
  }
  void equipment(long id) {
    jdbc.update("INSERT INTO lab_equipment(equipment_id,code,name,location,status) VALUES (?,?,?,?, 'AVAILABLE')",
        id, "NFR_" + id, "NFR equipment " + id, "isolated synthetic lab");
  }
  long booking(String state, Instant start) {
    jdbc.update("INSERT INTO lab_reservation(user_id,equipment_id,slot_start,slot_end,purpose,status) VALUES (?,1,?,?,?,?)",
        userId, Timestamp.from(start), Timestamp.from(start.plusSeconds(1800)), "NFR synthetic", state);
    return jdbc.queryForObject("SELECT MAX(reservation_id) FROM lab_reservation", Long.class);
  }
  Map<String, Object> state(long id) {
    Map<String, Object> row = jdbc.queryForMap("SELECT status,active_slot,reviewed_by,reviewed_at,review_reason,cancelled_at FROM lab_reservation WHERE reservation_id=?", id);
    var result = new LinkedHashMap<String, Object>();
    row.forEach((key, value) -> result.put(key, value == null ? null : value.toString()));
    result.put("activeSlotPresent", row.get("active_slot") != null);
    return result;
  }
  record Reply(int status, JsonNode body) {}
  Reply request(HttpClient http, String method, String path, String token, Object body) throws Exception {
    var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).timeout(Duration.ofSeconds(30));
    builder.header("Content-Type", "application/json");
    if (token != null) builder.header("Authorization", "Bearer " + token);
    builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
    var response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    return new Reply(response.statusCode(), json.readTree(response.body()));
  }
  Reply call(String method, String path, String token, Object body) throws Exception {
    return request(client, method, path, token, body);
  }
  void save(String name, Object value) throws Exception {
    Files.writeString(output.resolve(name), json.writerWithDefaultPrettyPrinter().writeValueAsString(value));
  }
  synchronized void record(String kind, Object value) throws Exception {
    Files.writeString(output.resolve("observations.jsonl"), json.writeValueAsString(Map.of("recordedAt", Instant.now().toString(), "kind", kind, "observation", value)) + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
  }
  <T> List<T> parallel(List<Callable<T>> tasks) throws Exception {
    var pool = Executors.newFixedThreadPool(tasks.size());
    var ready = new CountDownLatch(tasks.size()); var go = new CountDownLatch(1);
    try {
      List<Future<T>> futures = new ArrayList<>();
      for (var task : tasks) futures.add(pool.submit(() -> {ready.countDown(); if (!go.await(15, TimeUnit.SECONDS)) throw new IllegalStateException("start timeout"); return task.call();}));
      assertThat(ready.await(15, TimeUnit.SECONDS)).isTrue(); go.countDown();
      List<T> results = new ArrayList<>();
      for (var future : futures) results.add(future.get(40, TimeUnit.SECONDS));
      return results;
    } finally {go.countDown(); pool.shutdownNow();}
  }

  @Test @Order(1) void equipmentPerformanceAtRequiredScale() throws Exception {
    jdbc.update("DELETE FROM lab_equipment");
    Instant first = Instant.parse("2030-05-02T00:00:00Z");
    for (int e = 1; e <= 100; e++) {
      equipment(e);
      for (int s = 0; s < 10; s++) jdbc.update("INSERT INTO lab_reservation(user_id,equipment_id,slot_start,slot_end,purpose,status) VALUES (?,?,?,?,?,'APPROVED')",
          userId, e, Timestamp.from(first.plusSeconds(s * 1800)), Timestamp.from(first.plusSeconds((s + 1) * 1800)), "NFR performance");
    }
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lab_equipment", Integer.class)).isEqualTo(100);
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lab_reservation", Integer.class)).isEqualTo(1000);
    List<Map<String, Object>> reports = new ArrayList<>();
    for (String path : List.of("/lab/equipment", "/lab/equipment/1/availability?date=2030-05-02")) {
      List<Double> samples = new ArrayList<>();
      for (int i = 0; i < 110; i++) {
        long start = System.nanoTime();
        Reply r = call("GET", path, userToken, null);
        double ms = (System.nanoTime() - start) / 1_000_000.0;
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().path("code").asInt()).isEqualTo(200);
        JsonNode data = r.body().path("data");
        if (path.equals("/lab/equipment")) assertThat(data.size()).isEqualTo(100);
        else {
          assertThat(data.path("slots").size()).isEqualTo(24);
          long occupied = 0;
          for (var slot : data.path("slots")) if ("OCCUPIED".equals(slot.path("state").asText())) occupied++;
          assertThat(occupied).isEqualTo(10);
        }
        record("performance-request", Map.of("path", path, "index", i + 1, "warmup", i < 10, "durationMs", ms, "status", r.status()));
        if (i >= 10) samples.add(ms);
      }
      var sorted = samples.stream().sorted().toList();
      double p95 = sorted.get((int) Math.ceil(0.95 * sorted.size()) - 1);
      reports.add(Map.of("path", path, "warmup", 10, "samplesMs", samples, "p95Ms", p95, "thresholdMs", 500, "passed", p95 <= 500));
      save("performance.json", Map.of("equipmentCount", 100, "reservationCount", 1000, "measurement", "sequential authenticated loopback HTTP round trip including response body", "percentile", "nearest rank", "endpoints", reports));
      assertThat(p95).as(path + " p95 ms").isLessThanOrEqualTo(500);
    }
  }

  @Test @Order(2) void tenHttpClientsTwentyRoundsKeepOneOccupation() throws Exception {
    List<HttpClient> clients = new ArrayList<>();
    for (int i = 0; i < 10; i++) clients.add(newClient());
    for (int round = 1; round <= 20; round++) {
      jdbc.update("DELETE FROM lab_reservation");
      List<Callable<Reply>> tasks = new ArrayList<>();
      for (var http : clients) tasks.add(() -> request(http, "POST", "/lab/reservations", userToken, Map.of("equipmentId", 1, "slotStart", SLOT.toString(), "purpose", "NFR parallel HTTP")));
      List<Reply> replies = parallel(tasks);
      int occupied = jdbc.queryForObject("SELECT COUNT(*) FROM lab_reservation WHERE active_slot IS NOT NULL", Integer.class);
      record("http-create-round", Map.of("round", round, "responses", replies.stream().map(r -> Map.of("status", r.status(), "bizCode", r.body().path("bizCode").asText())).toList(), "activeRows", occupied));
      assertThat(replies.stream().filter(r -> r.status() == 200).count()).isEqualTo(1);
      assertThat(replies.stream().filter(r -> r.status() == 409 && "SLOT_CONFLICT".equals(r.body().path("bizCode").asText())).count()).isEqualTo(9);
      assertThat(occupied).isEqualTo(1);
      assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lab_reservation", Integer.class)).isEqualTo(1);
    }
  }

  @Test @Order(3) void tenDistinctMysqlConnectionsTwentyRoundsKeepOneOccupation() throws Exception {
    for (int round = 1; round <= 20; round++) {
      jdbc.update("DELETE FROM lab_reservation");
      var connected = new CountDownLatch(10);
      Set<Long> connectionIds = ConcurrentHashMap.newKeySet();
      List<Callable<String>> tasks = new ArrayList<>();
      for (int i = 0; i < 10; i++) tasks.add(() -> {
        try {
          return transactions.execute(tx -> {
            connectionIds.add(jdbc.queryForObject("SELECT CONNECTION_ID()", Long.class));
            connected.countDown();
            try {if (!connected.await(15, TimeUnit.SECONDS)) throw new IllegalStateException("10 physical connections not acquired");}
            catch (InterruptedException ex) {Thread.currentThread().interrupt(); throw new IllegalStateException(ex);}
            reservations.create(userId, new ReservationDtos.CreateInput(1L, SLOT, "NFR JDBC concurrent"));
            return "SUCCESS";
          });
        } catch (ApiException ex) {return ex.getCode() + ":" + ex.getBizCode();}
      });
      List<String> outcomes = parallel(tasks);
      int occupied = jdbc.queryForObject("SELECT COUNT(*) FROM lab_reservation WHERE active_slot IS NOT NULL", Integer.class);
      record("mysql-create-round", Map.of("round", round, "connectionIds", connectionIds.stream().sorted().toList(), "outcomes", outcomes, "activeRows", occupied));
      assertThat(connectionIds).hasSize(10);
      assertThat(Collections.frequency(outcomes, "SUCCESS")).isEqualTo(1);
      assertThat(Collections.frequency(outcomes, "409:SLOT_CONFLICT")).isEqualTo(9);
      assertThat(occupied).isEqualTo(1);
    }
  }

  List<Map<String, Object>> compete(long id) throws Exception {
    return parallel(List.of(
        () -> {Reply r = call("PUT", "/lab/reservations/" + id + "/review", adminToken, Map.of("action", "APPROVE")); return Map.of("operation", "approve", "status", r.status());},
        () -> {Reply r = call("POST", "/lab/reservations/" + id + "/cancel", userToken, null); return Map.of("operation", "cancel", "status", r.status());},
        () -> Map.of("operation", "expire", "updated", expiration.expireReservation(id, 1))));
  }

  @Test @Order(4) void approvalCancellationExpirationRaceAtThreeTimeBoundaries() throws Exception {
    for (int offset : List.of(-1, 0, 1)) {
      NOW.set(SLOT.plusSeconds(offset));
      for (int round = 1; round <= 20; round++) {
        jdbc.update("DELETE FROM lab_reservation"); long id = booking("PENDING", SLOT);
        var outcomes = compete(id); var after = state(id);
        record("three-way-race", Map.of("nowMinusSlotStartSeconds", offset, "round", round, "outcomes", outcomes, "final", after));
        for (var outcome : outcomes) if (outcome.containsKey("status")) assertThat((Integer) outcome.get("status")).isIn(200, 409);
        if (offset < 0) {
          assertThat(after.get("status")).isIn("APPROVED", "CANCELLED");
          assertThat(after.get("activeSlotPresent")).isEqualTo("APPROVED".equals(after.get("status")));
        } else {
          assertThat(after.get("status")).isEqualTo("EXPIRED");
          assertThat(after.get("activeSlotPresent")).isEqualTo(false);
          assertThat(outcomes.get(0).get("status")).isEqualTo(409);
        }
      }
    }
  }

  @Test @Order(5) void terminalStatesAndRepeatedApprovalKeepOriginalAudit() throws Exception {
    for (String initial : List.of("APPROVED", "CANCELLED", "REJECTED", "EXPIRED")) {
      jdbc.update("DELETE FROM lab_reservation"); long id = booking("PENDING", SLOT);
      NOW.set(BASE);
      if (initial.equals("APPROVED")) assertThat(call("PUT", "/lab/reservations/" + id + "/review", adminToken, Map.of("action", "APPROVE")).status()).isEqualTo(200);
      if (initial.equals("REJECTED")) assertThat(call("PUT", "/lab/reservations/" + id + "/review", adminToken, Map.of("action", "REJECT", "reason", "synthetic rejection")).status()).isEqualTo(200);
      if (initial.equals("CANCELLED")) assertThat(call("POST", "/lab/reservations/" + id + "/cancel", userToken, null).status()).isEqualTo(200);
      NOW.set(SLOT.plusSeconds(1));
      if (initial.equals("EXPIRED")) expiration.expireReservation(id, 1);
      var before = state(id); var outcomes = compete(id); var after = state(id);
      record("terminal-preservation", Map.of("initial", initial, "before", before, "outcomes", outcomes, "after", after));
      assertThat(after).isEqualTo(before);
      assertThat(after.get("status")).isEqualTo(initial);
      assertThat(after.get("activeSlotPresent")).isEqualTo(initial.equals("APPROVED"));
      if (initial.equals("APPROVED")) {
        assertThat(outcomes.get(0).get("status")).isEqualTo(200);
        assertThat(outcomes.get(1).get("status")).isEqualTo(409);
      }
    }
  }

  @Test @Order(6) void lockWaitRechecksClockBeforeApprovalAndCancellation() throws Exception {
    long id = booking("PENDING", SLOT); NOW.set(SLOT.minusSeconds(1));
    var pool = Executors.newFixedThreadPool(4);
    var locked = new CountDownLatch(1); var release = new CountDownLatch(1);
    try {
      Future<?> holder = pool.submit(() -> transactions.execute(tx -> {
        jdbc.queryForObject("SELECT equipment_id FROM lab_equipment WHERE equipment_id=1 FOR UPDATE", Long.class);
        locked.countDown();
        try {if (!release.await(20, TimeUnit.SECONDS)) throw new IllegalStateException("lock timeout");}
        catch (InterruptedException ex) {Thread.currentThread().interrupt(); throw new IllegalStateException(ex);}
        return null;
      }));
      assertThat(locked.await(10, TimeUnit.SECONDS)).isTrue();
      Future<Reply> approve = pool.submit(() -> call("PUT", "/lab/reservations/" + id + "/review", adminToken, Map.of("action", "APPROVE")));
      Future<Reply> cancel = pool.submit(() -> call("POST", "/lab/reservations/" + id + "/cancel", userToken, null));
      Future<Integer> expire = pool.submit(() -> expiration.expireReservation(id, 1));
      int waits = 0; long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
      while (System.nanoTime() < deadline) {
        waits = jdbc.queryForObject("SELECT COUNT(DISTINCT w.REQUESTING_ENGINE_TRANSACTION_ID) FROM performance_schema.data_lock_waits w JOIN performance_schema.data_locks l ON l.ENGINE_LOCK_ID=w.REQUESTING_ENGINE_LOCK_ID AND l.ENGINE=w.ENGINE WHERE l.OBJECT_SCHEMA=DATABASE() AND l.OBJECT_NAME='lab_equipment'", Integer.class);
        if (waits >= 3) break;
        Thread.sleep(10);
      }
      assertThat(waits).isGreaterThanOrEqualTo(3);
      NOW.set(SLOT); release.countDown(); holder.get(10, TimeUnit.SECONDS);
      Reply a = approve.get(10, TimeUnit.SECONDS), c = cancel.get(10, TimeUnit.SECONDS);
      int expired = expire.get(10, TimeUnit.SECONDS); var after = state(id);
      record("lock-boundary", Map.of("observedWaitingTransactions", waits, "approveStatus", a.status(), "cancelStatus", c.status(), "expirationUpdates", expired, "final", after));
      assertThat(a.status()).isEqualTo(409); assertThat(c.status()).isEqualTo(409);
      assertThat(after.get("status")).isEqualTo("EXPIRED");
      assertThat(after.get("activeSlotPresent")).isEqualTo(false);
    } finally {release.countDown(); pool.shutdownNow();}
  }

  @Test @Order(7) void completeHttpBusinessFlowOnFreshMigratedDatabase() throws Exception {
    String username = "nfr_registered";
    String password = "Synthetic-" + UUID.randomUUID();
    assertThat(call("POST", "/register", null, Map.of("username", username, "password", password)).status()).isEqualTo(200);
    Reply login = call("POST", "/login", null, Map.of("username", username, "password", password));
    assertThat(login.status()).isEqualTo(200); String token = login.body().path("token").asText();
    assertThat(token).isNotBlank();
    Reply equipment = call("POST", "/lab/equipment", adminToken, Map.of("code", "NFR_FLOW", "name", "NFR flow equipment", "location", "isolated", "description", "synthetic"));
    assertThat(equipment.status()).isEqualTo(200); long equipmentId = equipment.body().path("data").path("equipmentId").asLong();
    Reply reservation = call("POST", "/lab/reservations", token, Map.of("equipmentId", equipmentId, "slotStart", SLOT.toString(), "purpose", "NFR complete flow"));
    assertThat(reservation.status()).isEqualTo(200); long id = reservation.body().path("data").path("reservationId").asLong();
    assertThat(call("PUT", "/lab/reservations/" + id + "/review", adminToken, Map.of("action", "APPROVE")).status()).isEqualTo(200);
    NOW.set(SLOT);
    Reply started = call("POST", "/lab/usage/start/" + id, token, Map.of());
    assertThat(started.status()).isEqualTo(200); long usageId = started.body().path("data").path("usageId").asLong();
    NOW.set(SLOT.plusSeconds(600));
    Reply finished = call("POST", "/lab/usage/" + usageId + "/finish", token, Map.of("notes", "NFR complete flow"));
    assertThat(finished.status()).isEqualTo(200);
    assertThat(finished.body().path("data").path("durationSeconds").asLong()).isEqualTo(600);
    Reply records = call("GET", "/lab/usage", token, null);
    assertThat(records.status()).isEqualTo(200); assertThat(records.body().path("data").size()).isEqualTo(1);
    Reply statistics = call("GET", "/lab/usage/statistics", adminToken, null);
    assertThat(statistics.status()).isEqualTo(200);
    assertThat(statistics.body().path("data").path("completedUsageCount").asInt()).isEqualTo(1);
    assertThat(statistics.body().path("data").path("totalUsageSeconds").asLong()).isEqualTo(600);
    assertThat(call("GET", "/lab/usage/statistics", token, null).status()).isEqualTo(403);
    assertThat(call("GET", "/lab/usage", userToken, null).body().path("data").size()).isZero();
    record("complete-http-flow", Map.of("steps", List.of("register", "login", "create equipment", "reserve", "approve", "start", "finish", "query own record", "admin statistics", "role and ownership denial"), "completedUsageCount", 1, "durationSeconds", 600, "syntheticClockAdvanced", true, "kind", "AI automated reproduction, not human independent acceptance"));
  }
}
