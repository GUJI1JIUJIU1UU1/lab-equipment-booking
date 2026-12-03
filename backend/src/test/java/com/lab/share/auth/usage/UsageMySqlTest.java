package com.lab.share.auth.usage;

import static org.assertj.core.api.Assertions.*;
import java.net.URI;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import com.lab.share.auth.exception.ApiException;

/** Real engine tests only, never runs unless explicitly enabled against a guarded isolated URL. */
@EnabledIfEnvironmentVariable(named="US10_MYSQL_ENABLED", matches="true")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UsageMySqlTest {
  JdbcTemplate jdbc;
  TransactionTemplate transaction;
  UsageService service;
  final AtomicReference<CountDownLatch> lockEntered=new AtomicReference<>();
  final AtomicReference<Instant> now=new AtomicReference<>();
  final Instant initial=Instant.parse("2030-05-01T01:00:00.123456Z");
  @BeforeAll void migrateAndWire() {
    String url=System.getenv("US10_MYSQL_URL");
    if(url==null || !url.startsWith("jdbc:mysql://")) throw new IllegalStateException("Explicit isolated MySQL URL required");
    URI uri=URI.create(url.substring(5));
    if(!"127.0.0.1".equals(uri.getHost()) || uri.getPort()<1024 || uri.getUserInfo()!=null
        || uri.getFragment()!=null || !uri.getPath().matches("/us10_isolated_[a-z0-9_]+")
        || !Objects.equals(uri.getQuery(),"connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&preserveInstants=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true"))
      throw new IllegalStateException("Refusing non-isolated MySQL URL");
    var source=new DriverManagerDataSource(url,"root","");
    source.setDriverClassName("com.mysql.cj.jdbc.Driver");
    jdbc=new JdbcTemplate(source);
    // No clean and no pre-existing schema accepted: only a fresh explicitly named DB.
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()",Integer.class)).isZero();
    Flyway.configure().dataSource(source).target("2").load().migrate();
    jdbc.update("INSERT INTO sys_user(user_id,user_name,password,nick_name,role,status,created_at,updated_at) VALUES (1,'d_mysql_synthetic','unused','D synthetic','user','0',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
    jdbc.update("INSERT INTO lab_equipment(equipment_id,code,name,location,status) VALUES (1,'D_MYSQL','D synthetic','isolated','AVAILABLE')");
    insertBooking();
    Flyway.configure().dataSource(source).load().migrate();
    assertThat(jdbc.queryForObject("SELECT user_name FROM sys_user WHERE user_id=1",String.class)).isEqualTo("d_mysql_synthetic");
    assertThat(jdbc.queryForObject("SELECT purpose FROM lab_reservation WHERE reservation_id=1",String.class)).isEqualTo("synthetic before V3");
    transaction=new TransactionTemplate(new DataSourceTransactionManager(source));
    var clock=new Clock() {
      public ZoneId getZone(){return ZoneOffset.UTC;}
      public Clock withZone(ZoneId zone){return this;}
      public Instant instant(){return now.get();}
    };
    service=new UsageService(new UsageRepository(jdbc) {
      @Override public String lockEquipment(long id) {
        var latch=lockEntered.get();if(latch!=null)latch.countDown();
        return super.lockEquipment(id);
      }
    },clock);
  }
  void insertBooking() {
    jdbc.update("INSERT INTO lab_reservation(reservation_id,user_id,equipment_id,slot_start,slot_end,purpose,status) VALUES (1,1,1,?,?,'synthetic before V3','APPROVED')",ps->{
      ps.setTimestamp(1,Timestamp.from(initial),UsageRepository.utc());
      ps.setTimestamp(2,Timestamp.from(initial.plusSeconds(1800)),UsageRepository.utc());
    });
  }
  @BeforeEach void resetOnlyIsolatedSyntheticRows() {
    jdbc.update("DELETE FROM lab_usage");
    jdbc.update("UPDATE lab_equipment SET status='AVAILABLE' WHERE equipment_id=1");
    now.set(initial);
  }
  UsageDtos.Detail begin(){return transaction.execute(s->service.start(1,1));}
  UsageDtos.Detail finish(long id,String note){return transaction.execute(s->service.finish(1,id,note));}
  @Test void upgradePreservesV1V2SyntheticData() {
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM flyway_schema_history WHERE success=1 AND version IN ('1','2','3')",Integer.class)).isEqualTo(3);
    assertThat(jdbc.queryForObject("SELECT user_name FROM sys_user WHERE user_id=1",String.class)).isEqualTo("d_mysql_synthetic");
    assertThat(jdbc.queryForObject("SELECT purpose FROM lab_reservation WHERE reservation_id=1",String.class)).isEqualTo("synthetic before V3");
    assertThat(jdbc.queryForObject("SELECT status FROM lab_reservation WHERE reservation_id=1",String.class)).isEqualTo("APPROVED");
    assertThat(jdbc.queryForObject("SELECT code FROM lab_equipment WHERE equipment_id=1",String.class)).isEqualTo("D_MYSQL");
  }
  @Test void uniqueForeignKeyAndChecksAreEnforced() {
    begin();
    int constraintIndex=0;
    int[] expectedCodes={1062,1452,3819,3819,3819,3819,3819};
    for(String sql:List.of(
        "INSERT INTO lab_usage(reservation_id,actual_start) SELECT reservation_id,actual_start FROM lab_usage",
        "INSERT INTO lab_usage(reservation_id,actual_start) VALUES (999,UTC_TIMESTAMP(6))",
        "UPDATE lab_usage SET status='UNKNOWN'",
        "UPDATE lab_usage SET duration_seconds=-1",
        "UPDATE lab_usage SET status='COMPLETED'",
        "UPDATE lab_usage SET status='COMPLETED',actual_end=actual_start-INTERVAL 1 SECOND,duration_seconds=0",
        "UPDATE lab_usage SET actual_end=actual_start")) {
      int expected=expectedCodes[constraintIndex++];
      var error=catchThrowable(()->jdbc.update(sql));
      assertThat(error).as(sql).isInstanceOf(org.springframework.dao.DataAccessException.class);
      var cause=((org.springframework.dao.DataAccessException)error).getMostSpecificCause();
      assertThat(cause).isInstanceOf(SQLException.class);
      assertThat(((SQLException)cause).getErrorCode()).as(sql).isEqualTo(expected);
    }
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lab_usage",Integer.class)).isEqualTo(1);
  }
  @Test void connectorUtcMicrosecondsAndDurationRoundTrip() {
    var previous=TimeZone.getDefault();TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
    try {
      assertThat(jdbc.queryForObject("SELECT @@session.time_zone",String.class)).isEqualTo("+00:00");
      now.set(initial.plusNanos(789));var started=begin();assertThat(started.actualStart()).isEqualTo(initial);
      now.set(initial.plusSeconds(61).plusNanos(987654321));var ended=finish(started.usageId(),"UTC");
      assertThat(ended.actualEnd()).isEqualTo(initial.plusSeconds(61).plusNanos(987654000));
      assertThat(ended.durationSeconds()).isEqualTo(61);
      assertThat(jdbc.queryForObject("SELECT TIMESTAMPDIFF(SECOND,actual_start,actual_end) FROM lab_usage",Long.class)).isEqualTo(ended.durationSeconds());
      assertThat(jdbc.queryForObject("SELECT DATE_FORMAT(actual_start,'%Y-%m-%dT%H:%i:%s.%f') FROM lab_usage",String.class)).isEqualTo("2030-05-01T01:00:00.123456");
    } finally {TimeZone.setDefault(previous);}
  }
  @Test void thousandSupplementaryCharactersFitProductionVarchar() {
    var started=begin();var ended=finish(started.usageId(),"😀".repeat(1000));
    assertThat(ended.notes()).isEqualTo("😀".repeat(1000));
    assertThat(jdbc.queryForObject("SELECT CHAR_LENGTH(notes) FROM lab_usage",Integer.class)).isEqualTo(1000);
    assertThat(jdbc.queryForObject("SELECT LENGTH(notes) FROM lab_usage",Integer.class)).isEqualTo(4000);
    assertThat(jdbc.queryForObject("SELECT CHARACTER_MAXIMUM_LENGTH FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='lab_usage' AND column_name='notes'",Long.class)).isEqualTo(1000);
  }
  @Test void concurrentStartAndFinishKeepSingleFirstResult() throws Exception {
    var pool=Executors.newFixedThreadPool(4);var gate=new CountDownLatch(1);
    try {
      var calls=new ArrayList<Future<UsageDtos.Detail>>();
      for(int i=0;i<4;i++)calls.add(pool.submit(()->{gate.await();return begin();}));gate.countDown();
      var first=calls.get(0).get(10,TimeUnit.SECONDS);
      for(var call:calls)assertThat(call.get(10,TimeUnit.SECONDS)).isEqualTo(first);
      assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lab_usage",Integer.class)).isEqualTo(1);
      calls.clear();now.set(initial.plusSeconds(10));
      var finishReady=new CountDownLatch(4);var finishGo=new CountDownLatch(1);
      for(int i=0;i<4;i++){String note="first-writer-"+i;calls.add(pool.submit(()->{finishReady.countDown();finishGo.await();return finish(first.usageId(),note);}));}
      assertThat(finishReady.await(5,TimeUnit.SECONDS)).isTrue();finishGo.countDown();
      var ended=calls.get(0).get(10,TimeUnit.SECONDS);
      for(var call:calls)assertThat(call.get(10,TimeUnit.SECONDS)).isEqualTo(ended);
      now.set(initial.plusSeconds(3600));jdbc.update("UPDATE lab_equipment SET status='MAINTENANCE' WHERE equipment_id=1");
      assertThat(begin()).isEqualTo(ended);assertThat(finish(first.usageId(),"do not replace")).isEqualTo(ended);
    } finally {gate.countDown();pool.shutdownNow();}
  }
  void lockRace(boolean maintenance) throws Exception {
    var pool=Executors.newFixedThreadPool(2);var locked=new CountDownLatch(1);var release=new CountDownLatch(1);
    try {
      var holder=pool.submit(()->transaction.execute(s->{
        jdbc.queryForObject("SELECT equipment_id FROM lab_equipment WHERE equipment_id=1 FOR UPDATE",Long.class);locked.countDown();
        try{if(!release.await(10,TimeUnit.SECONDS))throw new IllegalStateException("release timeout");}catch(InterruptedException ex){throw new RuntimeException(ex);}
        if(maintenance)jdbc.update("UPDATE lab_equipment SET status='MAINTENANCE' WHERE equipment_id=1");return null;
      }));
      assertThat(locked.await(5,TimeUnit.SECONDS)).isTrue();
      var entered=new CountDownLatch(1);lockEntered.set(entered);var attempt=pool.submit(this::begin);
      assertThat(entered.await(5,TimeUnit.SECONDS)).isTrue();
      long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
      boolean waiting=false;
      do {
        waiting=jdbc.queryForObject("SELECT COUNT(*) FROM performance_schema.data_lock_waits w JOIN performance_schema.data_locks l ON l.ENGINE_LOCK_ID=w.REQUESTING_ENGINE_LOCK_ID AND l.ENGINE=w.ENGINE WHERE l.OBJECT_SCHEMA=DATABASE() AND l.OBJECT_NAME='lab_equipment'",Integer.class)>0;
        if(!waiting)Thread.sleep(10);
      } while(!waiting && System.nanoTime()<deadline);
      assertThat(waiting).as("actual InnoDB equipment lock wait observed").isTrue();
      if(!maintenance)now.set(initial.plusSeconds(1800));release.countDown();holder.get(5,TimeUnit.SECONDS);
      assertThatThrownBy(()->attempt.get(5,TimeUnit.SECONDS)).isInstanceOf(ExecutionException.class).hasCauseInstanceOf(ApiException.class);
      assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lab_usage",Integer.class)).isZero();
    } finally {lockEntered.set(null);release.countDown();pool.shutdownNow();}
  }
  @Test void lockWaitRechecksEndBoundary() throws Exception {lockRace(false);}
  @Test void lockWaitRechecksCommittedMaintenance() throws Exception {lockRace(true);}
}
