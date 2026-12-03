package com.lab.share.auth.usage;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.repository.UserRepository;
import com.lab.share.auth.security.TokenService;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:usage_query_isolated;MODE=MySQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
@AutoConfigureMockMvc
class UsageQueryIntegrationTest {
  @Autowired MockMvc mvc;
  @Autowired JdbcTemplate jdbc;
  @Autowired UserRepository users;
  @Autowired TokenService tokens;
  @Autowired ObjectMapper json;
  long uid,otherId,equipment,secondEquipment,first,last;
  String user,other,admin;
  @BeforeEach void setup() {
    for(String table:List.of("lab_usage","lab_reservation","lab_equipment","auth_session","sys_user")) jdbc.update("DELETE FROM "+table);
    User u=createUser("query_one","user");uid=u.getUserId();user="Bearer "+tokens.issue(u);
    u=createUser("query_two","user");otherId=u.getUserId();other="Bearer "+tokens.issue(u);
    admin="Bearer "+tokens.issue(createUser("query_admin","admin"));
    jdbc.update("INSERT INTO lab_equipment(code,name,location,status) VALUES ('Q1','设备一','实验室','AVAILABLE'),('Q2','设备二','实验室','MAINTENANCE')");
    equipment=jdbc.queryForObject("SELECT equipment_id FROM lab_equipment WHERE code='Q1'",Long.class);
    secondEquipment=jdbc.queryForObject("SELECT equipment_id FROM lab_equipment WHERE code='Q2'",Long.class);
    first=seed(uid,equipment,"2030-04-30T15:59:59Z",false);
    seed(otherId,secondEquipment,"2030-04-30T16:00:00Z",true);
    last=seed(uid,equipment,"2030-05-01T15:59:59Z",false);
    seed(otherId,equipment,"2030-05-01T16:00:00Z",true);
  }
  User createUser(String name,String role) {User u=new User();u.setUserName(name);u.setNickName(name);u.setRole(role);u.setPassword("unused");return users.saveAndFlush(u);}
  long seed(long owner,long eq,String slot,boolean completed) {
    Instant from=Instant.parse(slot),actual=Instant.parse("2030-06-01T01:00:00Z");
    jdbc.update("INSERT INTO lab_reservation(user_id,equipment_id,slot_start,slot_end,purpose,status) VALUES (?,?,?,?,'query','APPROVED')",ps->{
      ps.setLong(1,owner);ps.setLong(2,eq);ps.setTimestamp(3,Timestamp.from(from),UsageRepository.utc());ps.setTimestamp(4,Timestamp.from(from.plusSeconds(1800)),UsageRepository.utc());});
    long reservation=jdbc.queryForObject("SELECT MAX(reservation_id) FROM lab_reservation",Long.class);
    jdbc.update("INSERT INTO lab_usage(reservation_id,actual_start,actual_end,duration_seconds,status,notes) VALUES (?,?,?,?,?,'')",ps->{
      ps.setLong(1,reservation);ps.setTimestamp(2,Timestamp.from(actual),UsageRepository.utc());ps.setTimestamp(3,completed?Timestamp.from(actual.plusSeconds(60)):null,UsageRepository.utc());ps.setObject(4,completed?60L:null);ps.setString(5,completed?"COMPLETED":"IN_USE");});
    return jdbc.queryForObject("SELECT MAX(usage_id) FROM lab_usage",Long.class);
  }
  ResultActions query(String auth,String suffix) throws Exception {return mvc.perform(get("/lab/usage"+suffix).header("Authorization",auth));}
  @Test void bothQueryEndpointsPreserveSeededUtcTimesAndNullableFields() throws Exception {
    for(String endpoint:List.of("","/search")) {
      String array=endpoint.isEmpty()?"data":"rows";
      var completed=json.readTree(query(other,endpoint).andExpect(status().isOk()).andReturn()
          .getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).get(array);
      assertThat(completed.size()).isEqualTo(2);
      for(var row:completed) {
        assertThat(row.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(row.get("actualStart").asText()).isEqualTo("2030-06-01T01:00:00Z");
        assertThat(row.hasNonNull("actualEnd")).isTrue();
        assertThat(row.get("actualEnd").asText()).isEqualTo("2030-06-01T01:01:00Z");
        assertThat(row.hasNonNull("durationSeconds")).isTrue();
        assertThat(row.get("durationSeconds").asLong()).isEqualTo(60);
      }
      var inUse=json.readTree(query(user,endpoint).andExpect(status().isOk()).andReturn()
          .getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).get(array);
      assertThat(inUse.size()).isEqualTo(2);
      for(var row:inUse) {
        assertThat(row.get("status").asText()).isEqualTo("IN_USE");
        assertThat(row.get("actualStart").asText()).isEqualTo("2030-06-01T01:00:00Z");
        assertThat(row.has("actualEnd")).isTrue();assertThat(row.get("actualEnd").isNull()).isTrue();
        assertThat(row.has("durationSeconds")).isTrue();assertThat(row.get("durationSeconds").isNull()).isTrue();
      }
    }
  }
  @Test void listOwnershipShapeOrderAndNulls() throws Exception {
    query(user,"").andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(2))
        .andExpect(jsonPath("$.data[0].usageId").value(last)).andExpect(jsonPath("$.data[1].usageId").value(first));
    var row=json.readTree(query(user,"").andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).at("/data/0");
    assertThat(row.size()).isEqualTo(7);assertThat(row.get("actualEnd").isNull()).isTrue();assertThat(row.get("durationSeconds").isNull()).isTrue();
    assertThat(row.get("actualStart").asText()).isEqualTo("2030-06-01T01:00:00Z");
    assertThat(row.get("equipmentName").asText()).isEqualTo("设备一");assertThat(row.get("applicantName").asText()).isEqualTo("query_one");
    query(other,"").andExpect(jsonPath("$.data.length()").value(2)).andExpect(jsonPath("$.data[0].durationSeconds").value(60));
    query(admin,"").andExpect(jsonPath("$.data.length()").value(4));
    jdbc.update("UPDATE lab_usage SET actual_start='2031-01-01 00:00:00' WHERE usage_id=?",first);
    query(admin,"").andExpect(jsonPath("$.data[0].usageId").value(first));
  }
  @Test void paginationIntersectionAndEmptyPageTotal() throws Exception {
    query(admin,"/search").andExpect(status().isOk()).andExpect(jsonPath("$.total").value(4)).andExpect(jsonPath("$.rows.length()").value(4));
    query(admin,"/search?pageSize=1&pageNum=2").andExpect(jsonPath("$.rows[0].usageId").value(last)).andExpect(jsonPath("$.total").value(4));
    query(admin,"/search?pageSize=1&pageNum=5").andExpect(jsonPath("$.rows.length()").value(0)).andExpect(jsonPath("$.total").value(4));
    query(admin,"/search?userId="+otherId+"&equipmentId="+secondEquipment+"&status=COMPLETED&dateFrom=2030-05-01&dateTo=2030-05-01")
        .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.rows[0].equipmentName").value("设备二"));
    query(user,"/search?status=COMPLETED").andExpect(jsonPath("$.total").value(0));
    for(String parameter:List.of("userId","equipmentId"))query(admin,"/search?"+parameter+"=9223372036854775807").andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
  }
  @Test void shanghaiBoundaryAndRangeLimits() throws Exception {
    query(admin,"/search?dateFrom=2030-05-01&dateTo=2030-05-01").andExpect(jsonPath("$.total").value(2)).andExpect(jsonPath("$.rows[0].usageId").value(last));
    query(admin,"/search?dateFrom=2030-05-01&dateTo=2030-05-31").andExpect(status().isOk());
    query(admin,"/search?dateFrom=2030-05-01&dateTo=2030-06-01").andExpect(status().isBadRequest());
  }
  @Test void defaultTwentyMaximumHundredAndStablePageTraversal() throws Exception {
    for(int i=0;i<23;i++) seed(uid,equipment,Instant.parse("2032-01-01T00:00:00Z").plusSeconds(i*1800L).toString(),false);
    query(admin,"/search").andExpect(jsonPath("$.rows.length()").value(20)).andExpect(jsonPath("$.total").value(27));
    query(admin,"/search?pageSize=100").andExpect(status().isOk()).andExpect(jsonPath("$.rows.length()").value(27)).andExpect(jsonPath("$.total").value(27));
    List<Long> actual=new ArrayList<>();
    for(int page=1;page<=6;page++) {
      var body=json.readTree(query(admin,"/search?pageNum="+page+"&pageSize=5").andExpect(status().isOk())
          .andExpect(jsonPath("$.total").value(27)).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
      body.get("rows").forEach(row -> actual.add(row.get("usageId").asLong()));
    }
    assertThat(actual).containsExactlyElementsOf(jdbc.queryForList("SELECT usage_id FROM lab_usage ORDER BY actual_start DESC,usage_id DESC",Long.class));
    assertThat(new HashSet<>(actual)).hasSize(27);
  }
  @Test void invalidParametersAndForbiddenUserFilter() throws Exception {
    for(String p:List.of("equipmentId=0","equipmentId=-1","equipmentId=x","equipmentId=9223372036854775808","equipmentId=","userId=0","userId=x","status=","status=APPROVED","pageNum=0","pageNum=1.5","pageNum=2147483648","pageSize=0","pageSize=101","pageSize=x","pageSize=","dateFrom=2030-05-01","dateTo=2030-05-01","dateFrom=2030-02-30&dateTo=2030-03-01","dateFrom=2030-5-01&dateTo=2030-05-02","dateFrom=2030-05-02&dateTo=2030-05-01","dateFrom=&dateTo=","status=IN_USE&status=COMPLETED"))
      query(admin,"/search?"+p).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
    for(String value:List.of("",String.valueOf(uid),"x","0"))query(user,"/search?userId="+value).andExpect(status().isForbidden());
    for(String endpoint:List.of("","/search"))
      for(long owner:List.of(uid,otherId))
        query(user,endpoint+"?userId="+owner).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
  }
  @Test void authenticationAndDisabledIdentity() throws Exception {
    for(String path:List.of("/lab/usage","/lab/usage/search"))mvc.perform(get(path)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.rows").doesNotExist()).andExpect(jsonPath("$.data").doesNotExist());
    jdbc.update("UPDATE sys_user SET status='1' WHERE user_id=?",uid);
    query(user,"").andExpect(status().isUnauthorized());query(user,"/search").andExpect(status().isUnauthorized());
  }
  @Test void queriesNeverChangeReservationUsageOrSlots() throws Exception {
    jdbc.update("UPDATE lab_reservation SET slot_start=DATEADD('YEAR',-30,slot_start),slot_end=DATEADD('YEAR',-30,slot_end)");
    var bookings=jdbc.queryForList("SELECT * FROM lab_reservation");var usages=jdbc.queryForList("SELECT * FROM lab_usage");
    query(admin,"").andExpect(status().isOk());query(user,"/search").andExpect(status().isOk());
    assertThat(jdbc.queryForList("SELECT * FROM lab_reservation")).isEqualTo(bookings);
    assertThat(jdbc.queryForList("SELECT * FROM lab_usage")).isEqualTo(usages);
  }
}
