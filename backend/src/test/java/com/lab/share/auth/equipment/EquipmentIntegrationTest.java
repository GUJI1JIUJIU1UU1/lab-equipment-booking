package com.lab.share.auth.equipment;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.*;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.repository.*;
import com.lab.share.auth.security.TokenService;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EquipmentIntegrationTest {
  @TestConfiguration static class TimeConfig {
    @Bean @Primary Clock equipmentClock() { return Clock.fixed(Instant.parse("2030-05-01T01:00:00Z"), ZoneOffset.UTC); }
  }
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired JdbcTemplate jdbc;
  @Autowired UserRepository users;
  @Autowired SessionRepository sessions;
  @Autowired TokenService tokens;
  @Autowired TransactionTemplate transaction;
  long userId;
  String admin, user;
  @BeforeEach void setup() throws Exception {
    jdbc.update("DELETE FROM lab_reservation"); jdbc.update("DELETE FROM lab_equipment");
    sessions.deleteAll(); users.deleteAll();
    admin=account("admin_b","admin"); user=account("user_b","user");
    userId=users.findByUserName("user_b").orElseThrow().getUserId();
  }
  @AfterEach void cleanSharedRows() { jdbc.update("DELETE FROM lab_reservation"); jdbc.update("DELETE FROM lab_equipment"); }
  String account(String name,String role) {
    var u=new User(); u.setUserName(name);u.setNickName(name);u.setRole(role);u.setPassword("unused-test-hash");
    return "Bearer " + tokens.issue(users.saveAndFlush(u));
  }
  ResultActions send(MockHttpServletRequestBuilder request,Object body,String token) throws Exception {
    return mvc.perform(request.header("Authorization",token).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
  }
  long create(String code) throws Exception {
    var response=send(post("/lab/equipment"),Map.of("code",code,"name","显微镜","location","A101"),admin)
        .andExpect(status().isOk()).andExpect(jsonPath("$.data.description").value(""))
        .andExpect(jsonPath("$.data.status").value("AVAILABLE")).andReturn();
    return json.readTree(response.getResponse().getContentAsString()).path("data").path("equipmentId").asLong();
  }
  JsonNode availability(long id,String date) throws Exception {
    return json.readTree(mvc.perform(get("/lab/equipment/"+id+"/availability").param("date",date).header("Authorization",user))
      .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data");
  }
  @Test void equipmentCrudFiltersAndImmutableUniqueCode() throws Exception {
    long id=create("B001");create("B002");
    send(post("/lab/equipment"),Map.of("code","B001","name","x","location","y"),admin).andExpect(status().isConflict());
    send(put("/lab/equipment/"+id),Map.of("name","光学显微镜","location","B202","description","详情"),admin)
      .andExpect(status().isOk()).andExpect(jsonPath("$.data.code").value("B001"));
    send(put("/lab/equipment/"+id),Map.of("name","x","location","y","code","new"),admin).andExpect(status().isBadRequest());
    send(put("/lab/equipment/"+id+"/status"),Map.of("status","MAINTENANCE"),admin).andExpect(status().isOk());
    mvc.perform(get("/lab/equipment").param("q","光学").param("status","MAINTENANCE").header("Authorization",user))
      .andExpect(jsonPath("$.data.length()").value(1)).andExpect(jsonPath("$.data[0].equipmentId").value(id));
    mvc.perform(get("/lab/equipment/"+id).header("Authorization",user)).andExpect(jsonPath("$.data.description").value("详情"));
    mvc.perform(get("/lab/equipment").param("q","%").header("Authorization",user)).andExpect(jsonPath("$.data").isEmpty());
    mvc.perform(get("/lab/equipment/999999").header("Authorization",user)).andExpect(status().isNotFound());
  }
  @Test void rolesAndInputBoundaries() throws Exception {
    long id=create("auth");
    mvc.perform(get("/lab/equipment")).andExpect(status().isUnauthorized());
    send(post("/lab/equipment"),Map.of("code","x","name","x","location","y"),user).andExpect(status().isForbidden());
    send(put("/lab/equipment/"+id),Map.of("name","x","location","y"),user).andExpect(status().isForbidden());
    send(put("/lab/equipment/"+id+"/status"),Map.of("status","MAINTENANCE"),user).andExpect(status().isForbidden());
    for (var body:List.of(Map.of("code"," ","name","x","location","y"),Map.of("code","x".repeat(33),"name","x","location","y"),
        Map.of("code","x","name"," ","location","y"),Map.of("code","x","name","x","location","y","status","AVAILABLE")))
      send(post("/lab/equipment"),body,admin).andExpect(status().isBadRequest());
    send(put("/lab/equipment/"+id+"/status"),Map.of("status","BROKEN"),admin).andExpect(status().isBadRequest());
    mvc.perform(get("/lab/equipment").param("status","BROKEN").header("Authorization",user)).andExpect(status().isBadRequest());
    for(String date:List.of("2030-02-30","2030-5-01","2030-04-30","2030-05-08","nonsense"))
      mvc.perform(get("/lab/equipment/"+id+"/availability").param("date",date).header("Authorization",user)).andExpect(status().isBadRequest());
    mvc.perform(get("/lab/equipment/"+id+"/availability").header("Authorization",user)).andExpect(status().isBadRequest());
    availability(id,"2030-05-07");
  }

  @Test void equipmentStatusAcceptsOnlyTheNamedValues() throws Exception {
    long id=create("status-values");
    String path="/lab/equipment/"+id+"/status";
    for (Object invalid : List.of(0, 1, "0", "1", true, "available")) {
      send(put(path),Map.of("status",invalid),admin).andExpect(status().isBadRequest());
    }
    mvc.perform(get("/lab/equipment/"+id).header("Authorization",user))
        .andExpect(jsonPath("$.data.status").value("AVAILABLE"));
    send(put(path),Map.of("status","MAINTENANCE"),admin)
        .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("MAINTENANCE"));
  }
  void reserve(long id,int slot,String state) {
    LocalDateTime start=LocalDateTime.of(2030,5,1,0,0).plusMinutes(slot*30);
    jdbc.update("INSERT INTO lab_reservation(user_id,equipment_id,slot_start,slot_end,purpose,status) VALUES (?,?,?,?,?,?)",
      userId,id,start,start.plusMinutes(30),"private purpose",state);
  }
  @Test void realOccupationUtcBoundariesReleaseAndPrivacy() throws Exception {
    long id=create("slots");
    reserve(id,0,"PENDING"); reserve(id,1,"APPROVED"); reserve(id,2,"PENDING");
    reserve(id,3,"PENDING"); reserve(id,4,"APPROVED"); reserve(id,5,"CANCELLED");reserve(id,6,"REJECTED");reserve(id,7,"EXPIRED");
    var data=availability(id,"2030-05-01"); var slots=data.path("slots");
    assertThat(data.path("timezone").asText()).isEqualTo("Asia/Shanghai");
    assertThat(data.path("serverNow").asText()).isEqualTo("2030-05-01T01:00:00Z");
    assertThat(slots.size()).isEqualTo(24);
    assertThat(slots.get(0).path("slotStart").asText()).isEqualTo("2030-05-01T00:00:00Z");
    assertThat(slots.get(23).path("slotEnd").asText()).isEqualTo("2030-05-01T12:00:00Z");
    var expected=List.of("PAST","OCCUPIED","PAST","OCCUPIED","OCCUPIED","FREE","FREE","FREE");
    for(int i=0;i<8;i++) assertThat(slots.get(i).path("state").asText()).isEqualTo(expected.get(i));
    for(int i=0;i<24;i++) {
      assertThat(slots.get(i).size()).isEqualTo(3);
      assertThat(Instant.parse(slots.get(i).path("slotEnd").asText())).isEqualTo(Instant.parse(slots.get(i).path("slotStart").asText()).plusSeconds(1800));
    }
    assertThat(data.toString()).doesNotContain("purpose","userId","reservationId","applicant");
    jdbc.update("UPDATE lab_reservation SET status='CANCELLED' WHERE equipment_id=? AND status='APPROVED'",id);
    jdbc.update("UPDATE lab_reservation SET status='REJECTED' WHERE equipment_id=? AND slot_start>?",id,LocalDateTime.of(2030,5,1,1,0));
    assertThat(availability(id,"2030-05-01").path("slots").get(3).path("state").asText()).isEqualTo("FREE");
    send(put("/lab/equipment/"+id+"/status"),Map.of("status","MAINTENANCE"),admin).andExpect(status().isOk());
    for(var slot:availability(id,"2030-05-01").path("slots")) assertThat(slot.path("state").asText()).isEqualTo("MAINTENANCE");
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM lab_reservation WHERE equipment_id=?",Integer.class,id)).isEqualTo(8);
  }
  @Test void databaseRejectsDuplicateOccupationAndReleasesInactiveSlot() throws Exception {
    long id=create("unique");reserve(id,4,"PENDING");
    assertThatThrownBy(()->reserve(id,4,"APPROVED")).isInstanceOf(org.springframework.dao.DuplicateKeyException.class);
    jdbc.update("UPDATE lab_reservation SET status='EXPIRED' WHERE equipment_id=?",id);
    reserve(id,4,"APPROVED");
    assertThat(jdbc.queryForObject("SELECT COUNT(active_slot) FROM lab_reservation WHERE equipment_id=?",Integer.class,id)).isEqualTo(1);
  }
  @Test void statusWriteWaitsForSharedEquipmentLock() throws Exception {
    long id=create("lock");var held=new CountDownLatch(1);var release=new CountDownLatch(1);
    var pool=Executors.newFixedThreadPool(2);
    try {
      var locker=pool.submit(()->transaction.execute(s->{jdbc.queryForList("SELECT * FROM lab_equipment WHERE equipment_id=? FOR UPDATE",id);held.countDown();try{release.await(5,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}return null;}));
      assertThat(held.await(5,TimeUnit.SECONDS)).isTrue();
      var writer=pool.submit(()->send(put("/lab/equipment/"+id+"/status"),Map.of("status","MAINTENANCE"),admin).andExpect(status().isOk()));
      assertThatThrownBy(()->writer.get(200,TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
      release.countDown();locker.get(5,TimeUnit.SECONDS);writer.get(5,TimeUnit.SECONDS);
    } finally {release.countDown();pool.shutdownNow();}
  }
}
