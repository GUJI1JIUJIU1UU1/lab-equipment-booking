package com.lab.share.auth.usage;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.repository.UserRepository;
import com.lab.share.auth.security.TokenService;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:lab_usage_d_test;MODE=MySQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000")
@ActiveProfiles("test")
@AutoConfigureMockMvc
class UsageIntegrationTest {
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired JdbcTemplate jdbc;
  @Autowired UserRepository users;
  @Autowired TokenService tokens;
  @Autowired UsageService service;
  @org.springframework.boot.test.mock.mockito.SpyBean UsageRepository repository;
  @Autowired org.springframework.transaction.PlatformTransactionManager transactions;
  @MockBean Clock clock;
  long uid, otherId, booking, equipment;
  String token, admin, other;
  final Instant start = Instant.parse("2030-05-01T01:00:00Z");
  @BeforeEach void setup() {
    when(clock.instant()).thenReturn(start);
    when(clock.getZone()).thenReturn(ZoneOffset.UTC);
    jdbc.update("DELETE FROM lab_usage"); jdbc.update("DELETE FROM lab_reservation");
    jdbc.update("DELETE FROM lab_equipment"); jdbc.update("DELETE FROM auth_session"); jdbc.update("DELETE FROM sys_user");
    User u = user("usage_user", "user"); uid=u.getUserId(); token="Bearer "+tokens.issue(u);
    u=user("usage_other", "user"); otherId=u.getUserId(); other="Bearer "+tokens.issue(u);
    admin="Bearer "+tokens.issue(user("usage_admin", "admin"));
    jdbc.update("INSERT INTO lab_equipment(code,name,location,status) VALUES ('D001','D test','D room','AVAILABLE')");
    equipment=jdbc.queryForObject("SELECT equipment_id FROM lab_equipment WHERE code='D001'",Long.class);
    booking=booking(uid,start,start.plusSeconds(1800),"APPROVED");
  }
  User user(String name,String role) {
    User u=new User();u.setUserName(name);u.setNickName(name);u.setRole(role);u.setPassword("unused");return users.saveAndFlush(u);
  }
  long booking(long user,Instant from,Instant to,String state) {
    jdbc.update("INSERT INTO lab_reservation(user_id,equipment_id,slot_start,slot_end,purpose,status) VALUES (?,?,?,?,?,?)", ps->{
      ps.setLong(1,user);ps.setLong(2,equipment);ps.setTimestamp(3,Timestamp.from(from),UsageRepository.utc());
      ps.setTimestamp(4,Timestamp.from(to),UsageRepository.utc());ps.setString(5,"synthetic D");ps.setString(6,state);
    });
    return jdbc.queryForObject("SELECT MAX(reservation_id) FROM lab_reservation",Long.class);
  }
  ResultActions begin(String auth) throws Exception {
    return mvc.perform(post("/lab/usage/start/"+booking).header("Authorization",auth));
  }
  ResultActions finish(long id,String body) throws Exception {
    return mvc.perform(post("/lab/usage/"+id+"/finish").header("Authorization",token).contentType(MediaType.APPLICATION_JSON).content(body));
  }
  long beginId() throws Exception {
    return json.readTree(begin(token).andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).at("/data/usageId").asLong();
  }
  @Test void fullLifecycleAndPersistence() throws Exception {
    // Drive the real Controller and JSON serialization with a fixed server Clock.
    var started=json.readTree(begin(token).andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("data");
    assertThat(started.get("actualStart").asText()).isEqualTo("2030-05-01T01:00:00Z");
    assertThat(started.has("actualEnd")).isTrue();
    assertThat(started.get("actualEnd").isNull()).isTrue();
    assertThat(started.has("durationSeconds")).isTrue();
    assertThat(started.get("durationSeconds").isNull()).isTrue();
    long id=started.get("usageId").asLong();
    when(clock.instant()).thenReturn(start.plusSeconds(61).plusNanos(999999999));
    var ended=json.readTree(finish(id,"{\"notes\":\"完成\"}").andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("data");
    assertThat(ended.get("actualStart").asText()).isEqualTo("2030-05-01T01:00:00Z");
    assertThat(ended.get("actualEnd").asText()).isEqualTo("2030-05-01T01:01:01.999999Z");
    assertThat(ended.get("durationSeconds").asLong()).isEqualTo(61);
    assertThat(ended.get("status").asText()).isEqualTo("COMPLETED");
    var read=json.readTree(mvc.perform(get("/lab/usage/by-reservation/"+booking).header("Authorization",token))
        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("data");
    assertThat(read).isEqualTo(ended);
    jdbc.query("SELECT actual_start,actual_end,duration_seconds,notes FROM lab_usage WHERE usage_id=?",rs->{
      assertThat(rs.next()).isTrue();
      Instant persistedStart=rs.getTimestamp("actual_start",UsageRepository.utc()).toInstant();
      Instant persistedEnd=rs.getTimestamp("actual_end",UsageRepository.utc()).toInstant();
      assertThat(Instant.parse(read.get("actualStart").asText())).isEqualTo(persistedStart).isEqualTo(start);
      assertThat(Instant.parse(read.get("actualEnd").asText())).isEqualTo(persistedEnd).isEqualTo(start.plusSeconds(61).plusNanos(999999000));
      assertThat(rs.getLong("duration_seconds")).isEqualTo(read.get("durationSeconds").asLong()).isEqualTo(Duration.between(persistedStart,persistedEnd).getSeconds());
      assertThat(rs.getString("notes")).isEqualTo("完成");
      return null;
    },id);
    assertThat(jdbc.queryForObject("SELECT status FROM lab_reservation WHERE reservation_id=?",String.class,booking)).isEqualTo("APPROVED");
  }
  @Test void queryNullExplicitAndReadOnly() throws Exception {
    jdbc.update("UPDATE lab_reservation SET status='PENDING' WHERE reservation_id=?",booking);
    var body=mvc.perform(get("/lab/usage/by-reservation/"+booking).header("Authorization",token)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    assertThat(json.readTree(body).has("data")).isTrue();assertThat(json.readTree(body).get("data").isNull()).isTrue();
    assertThat(jdbc.queryForObject("SELECT status FROM lab_reservation WHERE reservation_id=?",String.class,booking)).isEqualTo("PENDING");
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lab_usage",Integer.class)).isZero();
  }
  @Test void inUseContainsNullEndFields() throws Exception {
    beginId(); var body=mvc.perform(get("/lab/usage/by-reservation/"+booking).header("Authorization",token)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    var d=json.readTree(body).get("data");assertThat(d.has("actualEnd")).isTrue();assertThat(d.get("actualEnd").isNull()).isTrue();assertThat(d.has("durationSeconds")).isTrue();
  }
  @Test void permissionsAllOperations() throws Exception {
    long id=beginId();
    for(String url:List.of("/lab/usage/start/"+booking,"/lab/usage/"+id+"/finish","/lab/usage/by-reservation/"+booking)) {
      boolean read=url.contains("by-reservation");
      for(var entry:Map.of("",401,admin,403,other,404).entrySet()) {
        var request=read?get(url):post(url).contentType(MediaType.APPLICATION_JSON).content("{}");
        if(!entry.getKey().isEmpty())request.header("Authorization",entry.getKey());
        mvc.perform(request).andExpect(status().is(entry.getValue()));
      }
    }
    jdbc.update("UPDATE sys_user SET status='1' WHERE user_id=?",uid);
    begin(token).andExpect(status().isUnauthorized());
    finish(id,"{}").andExpect(status().isUnauthorized());
    mvc.perform(get("/lab/usage/by-reservation/"+booking).header("Authorization",token)).andExpect(status().isUnauthorized());
    assertThat(service.find(uid,booking).status()).isEqualTo("IN_USE");
  }
  @ParameterizedTest @ValueSource(strings={"0","-1","not-a-number","9223372036854775808"})
  void invalidPathIdsReturn400WithoutWrites(String value) throws Exception {
    mvc.perform(get("/lab/usage/by-reservation/"+value).header("Authorization",token)).andExpect(status().isBadRequest());
    mvc.perform(post("/lab/usage/start/"+value).header("Authorization",token)).andExpect(status().isBadRequest());
    mvc.perform(post("/lab/usage/"+value+"/finish").header("Authorization",token).contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest());
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lab_usage",Integer.class)).isZero();
  }
  @Test void missingResources() throws Exception {
    mvc.perform(get("/lab/usage/by-reservation/999999").header("Authorization",token)).andExpect(status().isNotFound());
    mvc.perform(post("/lab/usage/start/999999").header("Authorization",token)).andExpect(status().isNotFound());
    finish(999999,"{}").andExpect(status().isNotFound());
  }
  @ParameterizedTest @ValueSource(strings={"PENDING","CANCELLED","REJECTED","EXPIRED"})
  void nonApproved(String state) throws Exception {jdbc.update("UPDATE lab_reservation SET status=? WHERE reservation_id=?",state,booking);begin(token).andExpect(status().isConflict());}
  @Test void halfOpenBoundary() throws Exception {
    when(clock.instant()).thenReturn(start.minusNanos(1));begin(token).andExpect(status().isConflict());
    when(clock.instant()).thenReturn(start.plusSeconds(1800));begin(token).andExpect(status().isConflict());
    when(clock.instant()).thenReturn(start);begin(token).andExpect(status().isOk());
  }
  @Test void maintenanceFirstStartDenied() throws Exception {jdbc.update("UPDATE lab_equipment SET status='MAINTENANCE'");begin(token).andExpect(status().isConflict()).andExpect(jsonPath("$.bizCode").value("EQUIPMENT_UNAVAILABLE"));}
  @Test void repeatsAndOvertimeMaintenanceFinish() throws Exception {
    long id=beginId();when(clock.instant()).thenReturn(start.plusSeconds(3600));jdbc.update("UPDATE lab_equipment SET status='MAINTENANCE'");
    begin(token).andExpect(status().isOk()).andExpect(jsonPath("$.data.usageId").value(id));
    finish(id,"{\"notes\":\"first\"}").andExpect(status().isOk());var first=service.find(uid,booking);
    when(clock.instant()).thenReturn(start.plusSeconds(4000));finish(id,"{\"notes\":\"replacement\"}").andExpect(status().isOk());
    begin(token).andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("COMPLETED"));assertThat(service.find(uid,booking)).isEqualTo(first);
  }
  @ParameterizedTest @ValueSource(strings={"null","[]","1","{\"notes\":null}","{\"notes\":42}","{\"notes\":true}","{\"notes\":[]}","{\"actualEnd\":\"2030-01-01T00:00:00Z\"}","{\"userId\":1}","{\"notes\":\"\",\"unknown\":0}"})
  void invalidInput(String body) throws Exception {long id=beginId();finish(id,body).andExpect(status().isBadRequest());assertThat(service.find(uid,booking).status()).isEqualTo("IN_USE");}
  @ParameterizedTest @ValueSource(strings={"{}","{\"notes\":\"\"}"})
  void emptyNotes(String body) throws Exception {finish(beginId(),body).andExpect(status().isOk()).andExpect(jsonPath("$.data.notes").value(""));}
  @Test void unicodeCodepoints() throws Exception {
    long id=beginId();finish(id,json.writeValueAsString(Map.of("notes","😀".repeat(1001)))).andExpect(status().isBadRequest());
    // H2 counts UTF-16 units; MySQL VARCHAR counts Unicode codepoints. Only this
    // isolated H2 test needs capacity adaptation; production V3 remains VARCHAR(1000).
    jdbc.execute("ALTER TABLE lab_usage ALTER COLUMN notes VARCHAR(2000)");
    try {
      finish(id,json.writeValueAsString(Map.of("notes","😀".repeat(1000)))).andExpect(status().isOk());
      assertThat(service.find(uid,booking).notes()).isEqualTo("😀".repeat(1000));
    } finally {
      jdbc.update("DELETE FROM lab_usage");
      jdbc.execute("ALTER TABLE lab_usage ALTER COLUMN notes VARCHAR(1000)");
    }
  }
  @Test void startRejectsClientFields() throws Exception {
    for(String body:List.of("null","[]","{\"userId\":1}","{\"actualStart\":\"2030-01-01T00:00:00Z\"}"))
      mvc.perform(post("/lab/usage/start/"+booking).header("Authorization",token).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
  }
  @Test void nextBookingCanStartWhilePreviousInUse() {
    service.start(uid,booking);when(clock.instant()).thenReturn(start.plusSeconds(1800));
    long next=booking(otherId,start.plusSeconds(1800),start.plusSeconds(3600),"APPROVED");
    assertThat(service.start(otherId,next).status()).isEqualTo("IN_USE");assertThat(service.find(uid,booking).status()).isEqualTo("IN_USE");
  }
  @Test void clockRegressionDoesNotCorrupt() {
    var value=service.start(uid,booking);when(clock.instant()).thenReturn(start.minusSeconds(1));
    assertThatThrownBy(()->service.finish(uid,value.usageId(),"bad")).isInstanceOf(com.lab.share.auth.exception.ApiException.class);
    assertThat(service.find(uid,booking)).isEqualTo(value);
  }
  @Test void concurrentStartAndFinishKeepFirstResult() throws Exception {
    var pool=Executors.newFixedThreadPool(4);
    try {
      var gate=new CountDownLatch(1);var calls=new ArrayList<Future<UsageDtos.Detail>>();
      for(int i=0;i<4;i++) calls.add(pool.submit(()->{gate.await();return service.start(uid,booking);}));gate.countDown();
      var first=calls.get(0).get(10,TimeUnit.SECONDS);for(var call:calls)assertThat(call.get(10,TimeUnit.SECONDS)).isEqualTo(first);
      assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lab_usage",Integer.class)).isEqualTo(1);
      calls.clear();when(clock.instant()).thenReturn(start.plusSeconds(12));
      var finishReady=new CountDownLatch(4);var finishGo=new CountDownLatch(1);
      for(int i=0;i<4;i++){String note="note"+i;calls.add(pool.submit(()->{finishReady.countDown();finishGo.await();return service.finish(uid,first.usageId(),note);}));}
      assertThat(finishReady.await(5,TimeUnit.SECONDS)).isTrue();finishGo.countDown();
      var ended=calls.get(0).get(10,TimeUnit.SECONDS);for(var call:calls)assertThat(call.get(10,TimeUnit.SECONDS)).isEqualTo(ended);
    } finally {pool.shutdownNow();}
  }
  @Test void databaseConstraints() {
    var value=service.start(uid,booking);
    assertThatThrownBy(()->jdbc.update("INSERT INTO lab_usage(reservation_id,actual_start) SELECT reservation_id,actual_start FROM lab_usage")).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    assertThatThrownBy(()->jdbc.update("UPDATE lab_usage SET status='COMPLETED' WHERE usage_id=?",value.usageId())).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    assertThatThrownBy(()->jdbc.update("UPDATE lab_usage SET duration_seconds=-1 WHERE usage_id=?",value.usageId())).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
  }
  @ParameterizedTest @ValueSource(booleans={false,true})
  void checksLatestStateAfterEquipmentLock(boolean maintenance) throws Exception {
    var pool=Executors.newFixedThreadPool(2);
    var locked=new CountDownLatch(1);var release=new CountDownLatch(1);
    var transaction=new org.springframework.transaction.support.TransactionTemplate(transactions);
    try {
      var holder=pool.submit(()->transaction.execute(status->{
        jdbc.queryForObject("SELECT equipment_id FROM lab_equipment WHERE equipment_id=? FOR UPDATE",Long.class,equipment);
        locked.countDown();
        try {if(!release.await(5,TimeUnit.SECONDS))throw new IllegalStateException("test release timeout");}
        catch(InterruptedException ex){throw new RuntimeException(ex);}
        if(maintenance)jdbc.update("UPDATE lab_equipment SET status='MAINTENANCE' WHERE equipment_id=?",equipment);
        return null;
      }));
      assertThat(locked.await(5,TimeUnit.SECONDS)).isTrue();
      var entered=new CountDownLatch(1);
      doAnswer(call->{entered.countDown();return call.callRealMethod();}).when(repository).lockEquipment(equipment);
      var attempt=pool.submit(()->service.start(uid,booking));
      assertThat(entered.await(5,TimeUnit.SECONDS)).isTrue();
      if(!maintenance)when(clock.instant()).thenReturn(start.plusSeconds(1800));
      release.countDown();holder.get(5,TimeUnit.SECONDS);
      assertThatThrownBy(()->attempt.get(5,TimeUnit.SECONDS)).isInstanceOf(ExecutionException.class)
          .hasCauseInstanceOf(com.lab.share.auth.exception.ApiException.class);
      assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lab_usage",Integer.class)).isZero();
    } finally {release.countDown();pool.shutdownNow();}
  }

  @Test void otherAndMissingHaveSameMessage() throws Exception {
    String hidden=mvc.perform(get("/lab/usage/by-reservation/"+booking).header("Authorization",other)).andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
    String absent=mvc.perform(get("/lab/usage/by-reservation/999999").header("Authorization",other)).andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
    assertThat(json.readTree(hidden)).isEqualTo(json.readTree(absent));
  }

  @Test void unauthorizedRequestsNeverTakeEquipmentLock() {
    var first=service.start(uid,booking);
    clearInvocations(repository);
    assertThatThrownBy(()->service.start(otherId,booking)).isInstanceOf(com.lab.share.auth.exception.ApiException.class);
    assertThatThrownBy(()->service.finish(otherId,first.usageId(),"no")).isInstanceOf(com.lab.share.auth.exception.ApiException.class);
    verify(repository,never()).lockEquipment(org.mockito.ArgumentMatchers.anyLong());
  }

}
