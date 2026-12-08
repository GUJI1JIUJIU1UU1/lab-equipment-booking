package com.lab.share.auth.statistics;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.repository.UserRepository;
import com.lab.share.auth.reservation.ReservationExpirationScheduler;
import com.lab.share.auth.usage.UsageService;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:statistics_isolated;MODE=MySQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
@AutoConfigureMockMvc
class StatisticsIntegrationTest {
  @Autowired MockMvc mvc;
  @Autowired JdbcTemplate jdbc;
  @Autowired ObjectMapper json;
  @Autowired UserRepository users;
  @Autowired UsageService usage;
  @MockBean Clock clock;
  @MockBean ReservationExpirationScheduler scheduler;
  long uid, a, b, c;
  @BeforeEach void setup() {
    when(clock.getZone()).thenReturn(ZoneOffset.UTC);
    when(clock.instant()).thenReturn(Instant.parse("2030-05-01T00:00:00Z"));
    jdbc.update("DELETE FROM lab_usage"); jdbc.update("DELETE FROM lab_reservation");
    jdbc.update("DELETE FROM lab_equipment"); jdbc.update("DELETE FROM auth_session"); jdbc.update("DELETE FROM sys_user");
    User person = new User(); person.setUserName("statistics-user"); person.setNickName("统计测试");
    person.setRole("user"); person.setPassword("unused"); uid=users.saveAndFlush(person).getUserId();
    a=equipment("A"); b=equipment("B"); c=equipment("C");
    equipment("NO_BOOKING");
  }
  long equipment(String code) {
    jdbc.update("INSERT INTO lab_equipment(code,name,location,status) VALUES (?,?,'测试','AVAILABLE')",code,"同名设备");
    return jdbc.queryForObject("SELECT equipment_id FROM lab_equipment WHERE code=?",Long.class,code);
  }
  long booking(long equipment, String start, String status) {
    Instant from=Instant.parse(start);
    jdbc.update("INSERT INTO lab_reservation(user_id,equipment_id,slot_start,slot_end,purpose,status) VALUES (?,?,?,?,?,?)",ps->{
      var utc=Calendar.getInstance(TimeZone.getTimeZone("UTC"));
      ps.setLong(1,uid);ps.setLong(2,equipment);ps.setTimestamp(3,Timestamp.from(from),utc);
      ps.setTimestamp(4,Timestamp.from(from.plusSeconds(3600)),utc);ps.setString(5,"统计测试");ps.setString(6,status);
    });
    return jdbc.queryForObject("SELECT MAX(reservation_id) FROM lab_reservation",Long.class);
  }
  void completed(long id, String start, long seconds) {
    when(clock.instant()).thenReturn(Instant.parse(start));
    var begun=usage.start(uid,id);
    when(clock.instant()).thenReturn(Instant.parse(start).plusSeconds(seconds));
    usage.finish(uid,begun.usageId(),"");
  }
  JsonNode read(String path) throws Exception {
    return json.readTree(mvc.perform(get(path).with(user("admin").roles("ADMIN")))
        .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
        .andReturn().getResponse().getContentAsString()).get("data");
  }
  void totals(JsonNode node,long reservations,long approved,long finished,long seconds) {
    assertThat(node.get("reservationCount").asLong()).isEqualTo(reservations);
    assertThat(node.get("approvedCount").asLong()).isEqualTo(approved);
    assertThat(node.get("completedUsageCount").asLong()).isEqualTo(finished);
    assertThat(node.get("totalUsageSeconds").asLong()).isEqualTo(seconds);
  }
  @Test void emptyDatabaseReturnsZerosAndEmptyArrays() throws Exception {
    totals(read("/lab/usage/statistics"),0,0,0,0);
    var result=read("/lab/usage/statistics/range?dateFrom=2030-05-02&dateTo=2030-05-02");
    totals(result.get("totals"),0,0,0,0);
    assertThat(result.get("equipment").size()).isZero();assertThat(result.get("ranking").size()).isZero();
  }
  @Test void allStatusesShanghaiBoundariesCrossMidnightAndRankingReconcile() throws Exception {
    // May 2 starts at May 1 16:00 UTC. Just before it must be excluded.
    long outside=booking(a,"2030-05-01T15:00:00Z","APPROVED");
    completed(outside,"2030-05-01T15:30:00Z",7200); // Finishes inside range but belongs to May 1.
    long first=booking(a,"2030-05-01T16:00:00Z","APPROVED");
    completed(first,"2030-05-01T16:00:00Z",61);
    booking(a,"2030-05-01T17:00:00Z","PENDING");
    booking(a,"2030-05-01T18:00:00Z","REJECTED");
    booking(a,"2030-05-01T19:00:00Z","CANCELLED");
    booking(a,"2030-05-01T20:00:00Z","EXPIRED");
    long inUse=booking(a,"2030-05-01T21:00:00Z","APPROVED");
    when(clock.instant()).thenReturn(Instant.parse("2030-05-01T21:00:00Z"));usage.start(uid,inUse);
    long crossing=booking(b,"2030-05-02T15:59:59.999999Z","APPROVED");
    completed(crossing,"2030-05-02T15:59:59.999999Z",3661);
    booking(c,"2030-05-02T01:00:00Z","CANCELLED");
    booking(c,"2030-05-02T16:00:00Z","APPROVED"); // May 3 excluded.
    var result=read("/lab/usage/statistics/range?dateFrom=2030-05-02&dateTo=2030-05-02");
    totals(result.get("totals"),8,3,2,3722);
    assertThat(result.get("timeZone").asText()).isEqualTo("Asia/Shanghai");
    assertThat(result.get("equipment").size()).isEqualTo(3);
    totals(result.get("equipment").get(0),1,1,1,3661);
    totals(result.get("equipment").get(1),6,2,1,61);
    totals(result.get("equipment").get(2),1,0,0,0);
    assertThat(result.get("equipment")).isEqualTo(result.get("ranking"));
    assertThat(result.get("ranking").get(0).get("equipmentId").asLong()).isEqualTo(b);
    assertThat(result.get("ranking").get(1).get("equipmentId").asLong()).isEqualTo(a);
    assertThat(result.get("ranking").get(2).get("equipmentId").asLong()).isEqualTo(c);
    totals(read("/lab/usage/statistics"),10,5,3,10922);
    // Statistics must be read-only, including old pending reservations.
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lab_reservation WHERE status='PENDING'",Long.class)).isEqualTo(1);
    var expanded=read("/lab/usage/statistics/range?dateFrom=2030-05-01&dateTo=2030-05-03");
    assertThat(expanded.get("totals")).isEqualTo(read("/lab/usage/statistics"));
  }
  @Test void tiedDurationsHaveStableIdOrderingAndZeroDurationStillCounts() throws Exception {
    long second=booking(b,"2030-05-02T01:00:00Z","APPROVED");
    completed(second,"2030-05-02T01:00:00Z",0);
    booking(a,"2030-05-02T01:00:00Z","REJECTED");
    var result=read("/lab/usage/statistics/range?dateFrom=2030-05-02&dateTo=2030-05-02");
    totals(result.get("totals"),2,1,1,0);
    assertThat(result.get("ranking").get(0).get("equipmentId").asLong()).isEqualTo(a);
    assertThat(result.get("ranking").get(1).get("equipmentId").asLong()).isEqualTo(b);
    assertThat(result.get("equipment")).isEqualTo(result.get("ranking"));
  }
  @Test void completionChangesCountsOnceAndKeepsApprovedCount() throws Exception {
    long id=booking(a,"2030-12-31T15:30:00Z","APPROVED");
    when(clock.instant()).thenReturn(Instant.parse("2030-12-31T15:30:00Z"));
    var begun=usage.start(uid,id);
    totals(read("/lab/usage/statistics"),1,1,0,0);
    when(clock.instant()).thenReturn(Instant.parse("2030-12-31T16:30:01Z"));
    usage.finish(uid,begun.usageId(),"");
    usage.finish(uid,begun.usageId(),"");
    totals(read("/lab/usage/statistics/range?dateFrom=2030-12-31&dateTo=2030-12-31").get("totals"),1,1,1,3601);
    totals(read("/lab/usage/statistics/range?dateFrom=2031-01-01&dateTo=2031-01-01").get("totals"),0,0,0,0);
  }
  @Test void responseUsesAgreedFieldNames() throws Exception {
    var basic=read("/lab/usage/statistics");
    var basicFields=new ArrayList<String>();basic.fieldNames().forEachRemaining(basicFields::add);
    assertThat(basicFields).containsExactlyInAnyOrder(
        "reservationCount","approvedCount","completedUsageCount","totalUsageSeconds");
    booking(a,"2030-05-02T01:00:00Z","APPROVED");
    var range=read("/lab/usage/statistics/range?dateFrom=2030-05-02&dateTo=2030-05-02");
    assertThat(range.get("dateFrom").asText()).isEqualTo("2030-05-02");
    assertThat(range.get("dateTo").asText()).isEqualTo("2030-05-02");
    assertThat(range.has("startDate") || range.has("endDate") || range.has("summary")).isFalse();
    totals(range.get("totals"),1,1,0,0);
    var rowFields=new ArrayList<String>();range.get("equipment").get(0).fieldNames().forEachRemaining(rowFields::add);
    assertThat(rowFields).containsExactlyInAnyOrder("equipmentId","equipmentName",
        "reservationCount","approvedCount","completedUsageCount","totalUsageSeconds");
    // The renamed date parameters are required, even when old parameter names are sent.
    mvc.perform(get("/lab/usage/statistics/range?startDate=2030-05-02&endDate=2030-05-02")
        .with(user("admin").roles("ADMIN"))).andExpect(status().isBadRequest());
  }
  @ParameterizedTest
  @CsvSource({"2030-05-01,2030-05-31,2030-06-01", "2030-12-15,2031-01-14,2031-01-15",
      "2032-02-01,2032-03-02,2032-03-03"})
  void inclusive31DaysAllowedBut32Rejected(String from,String last,String tooFar) throws Exception {
    var zone=ZoneId.of("Asia/Shanghai");
    booking(a,LocalDate.parse(from).atStartOfDay(zone).toInstant().toString(),"APPROVED");
    booking(b,LocalDate.parse(last).atTime(23,59,59).atZone(zone).toInstant().toString(),"APPROVED");
    totals(read("/lab/usage/statistics/range?dateFrom="+from+"&dateTo="+last).get("totals"),2,2,0,0);
    mvc.perform(get("/lab/usage/statistics/range").param("dateFrom",from).param("dateTo",tooFar)
        .with(user("admin").roles("ADMIN"))).andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value(400)).andExpect(jsonPath("$.msg").value("日期范围包含首尾，最多31天"));
  }
  @ParameterizedTest
  @ValueSource(strings={"", "?dateFrom=2030-05-01", "?dateTo=2030-05-01",
      "?dateFrom=2030-05-03&dateTo=2030-05-02", "?dateFrom=2030-02-29&dateTo=2030-03-01",
      "?dateFrom=2030-5-01&dateTo=2030-05-02", "?dateFrom=bad&dateTo=2030-05-02",
      "?dateFrom=&dateTo=2030-05-02", "?dateFrom=0000-01-01&dateTo=2030-05-02"})
  void invalidRangeIs400(String query) throws Exception {
    mvc.perform(get("/lab/usage/statistics/range"+query).with(user("admin").roles("ADMIN")))
        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
  }
  @ParameterizedTest @ValueSource(strings={"/lab/usage/statistics","/lab/usage/statistics/range?dateFrom=2030-05-01&dateTo=2030-05-02"})
  void bothEndpointsEnforceAuthenticationAndAdminRole(String path) throws Exception {
    mvc.perform(get(path)).andExpect(status().isUnauthorized());
    mvc.perform(get(path).with(user("ordinary").roles("USER"))).andExpect(status().isForbidden());
    mvc.perform(get(path).with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
  }
}

