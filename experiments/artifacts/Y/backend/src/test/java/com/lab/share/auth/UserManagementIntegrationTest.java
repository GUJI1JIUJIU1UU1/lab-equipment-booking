package com.lab.share.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.repository.SessionRepository;
import com.lab.share.auth.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserManagementIntegrationTest {
  private static final String PASSWORD = "Test-password-2026";
  private static String passwordHash;
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired UserRepository users;
  @Autowired SessionRepository sessions;
  @Autowired PasswordEncoder encoder;
  @Autowired JdbcTemplate jdbc;
  private User admin;
  private User secondAdmin;
  private User regular;
  private User other;
  private String adminToken;

  @BeforeEach
  void setup() throws Exception {
    // Test-only historical foreign key: the supplied project has no reservation tables yet.
    jdbc.execute("create table if not exists test_user_history (id bigint primary key, user_id bigint not null references sys_user(user_id), details varchar(100))");
    jdbc.update("delete from test_user_history");
    sessions.deleteAllInBatch();
    users.deleteAllInBatch();
    if (passwordHash == null) passwordHash = encoder.encode(PASSWORD);
    admin = seed("administrator", "admin");
    secondAdmin = seed("second_admin", "admin");
    regular = seed("researcher", "user");
    other = seed("another_user", "user");
    adminToken = login(admin.getUserName());
  }

  @Test
  void anonymousCannotListOrChangeStatus() throws Exception {
    mvc.perform(get("/lab/accounts/users")).andExpect(status().isUnauthorized());
    mvc.perform(put(statusUrl(regular)).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"1\"}"))
        .andExpect(status().isUnauthorized());
    assertThat(users.findById(regular.getUserId()).orElseThrow().getStatus()).isEqualTo("0");
  }

  @Test
  void ordinaryUsersCannotListManageOthersOrThemselves() throws Exception {
    String token = login(regular.getUserName());
    mvc.perform(get("/lab/accounts/users").header("Authorization", bearer(token)))
        .andExpect(status().isForbidden());
    for (User target : List.of(admin, regular, other)) {
      change(token, target, "1").andExpect(status().isForbidden());
      assertThat(users.findById(target.getUserId()).orElseThrow().getStatus()).isEqualTo("0");
    }
    // Authorization precedes malformed input handling.
    mvc.perform(put("/lab/accounts/users/invalid/status").header("Authorization", bearer(token))
        .contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void administratorListsAccountsWithoutCredentialsOrSessions() throws Exception {
    var result = mvc.perform(get("/lab/accounts/users").header("Authorization", bearer(adminToken)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data", hasSize(4)))
        .andExpect(jsonPath("$.data[0].userId").value(admin.getUserId()))
        .andExpect(jsonPath("$.data[0].role").value("admin"))
        .andExpect(jsonPath("$.data[2].role").value("user"))
        .andExpect(jsonPath("$.data[2].status").value("0")).andReturn();
    for (JsonNode account : json.readTree(result.getResponse().getContentAsString()).get("data")) {
      assertThat(account.size()).isEqualTo(5);
      assertThat(account.has("password")).isFalse();
      assertThat(account.has("token")).isFalse();
      assertThat(account.has("tokenHash")).isFalse();
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "1"})
  void allAdministratorAccountsAreProtectedIncludingSelf(String status) throws Exception {
    for (User target : List.of(admin, secondAdmin)) {
      change(adminToken, target, status).andExpect(status().isForbidden())
          .andExpect(jsonPath("$.bizCode").value("ADMIN_PROTECTED"));
      assertThat(users.findById(target.getUserId()).orElseThrow().getStatus()).isEqualTo("0");
    }
    mvc.perform(get("/getInfo").header("Authorization", bearer(adminToken))).andExpect(status().isOk());
  }

  @Test
  void disablingRevokesAllExistingLoginsAndRestoringRequiresNewLogin() throws Exception {
    String first = login(regular.getUserName());
    String second = login(regular.getUserName());
    String unaffected = login(other.getUserName());
    change(adminToken, regular, "1").andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("1"));
    assertThat(sessions.findAll()).noneMatch(s -> s.getUserId().equals(regular.getUserId()));
    for (String oldToken : List.of(first, second)) assertTokenRejected(oldToken);
    mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(credentials(regular.getUserName())))
        .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.msg").value("账号已停用"));
    mvc.perform(get("/getInfo").header("Authorization", bearer(unaffected))).andExpect(status().isOk());
    change(adminToken, regular, "0").andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("0"));
    for (String oldToken : List.of(first, second)) assertTokenRejected(oldToken);
    String newToken = login(regular.getUserName());
    assertThat(newToken).isNotIn(first, second);
    mvc.perform(get("/getInfo").header("Authorization", bearer(newToken)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.user.userId").value(regular.getUserId()));
    mvc.perform(get("/lab/overview").header("Authorization", bearer(newToken))).andExpect(status().isOk());
  }

  @Test
  void accountStatusIsCheckedEvenIfASessionHasNotBeenRevoked() throws Exception {
    String token = login(regular.getUserName());
    regular.setStatus("1");
    users.saveAndFlush(regular);
    mvc.perform(get("/getInfo").header("Authorization", bearer(token)))
        .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.msg").value("账号已停用"));
  }

  @Test
  void statusChangesPreserveIdentityCredentialsProfileAndHistoricalRelations() throws Exception {
    regular.setEmail("researcher@example.test");
    regular.setPhonenumber("13800138000");
    regular.setSex("1");
    regular = users.saveAndFlush(regular);
    // Compare persisted timestamp precision, rather than the pre-roundtrip nanoseconds.
    regular = users.findById(regular.getUserId()).orElseThrow();
    var created = regular.getCreatedAt();
    jdbc.update("insert into test_user_history (id, user_id, details) values (1, ?, 'completed reservation')", regular.getUserId());
    for (String next : List.of("1", "1", "0", "0")) change(adminToken, regular, next).andExpect(status().isOk());
    User preserved = users.findById(regular.getUserId()).orElseThrow();
    assertThat(users.count()).isEqualTo(4);
    assertThat(preserved.getUserName()).isEqualTo(regular.getUserName());
    assertThat(preserved.getNickName()).isEqualTo(regular.getNickName());
    assertThat(preserved.getPassword()).isEqualTo(passwordHash);
    assertThat(preserved.getRole()).isEqualTo("user");
    assertThat(preserved.getEmail()).isEqualTo("researcher@example.test");
    assertThat(preserved.getPhonenumber()).isEqualTo("13800138000");
    assertThat(preserved.getSex()).isEqualTo("1");
    assertThat(preserved.getCreatedAt()).isEqualTo(created);
    assertThat(jdbc.queryForObject("select user_id from test_user_history where id=1", Long.class)).isEqualTo(regular.getUserId());
    assertThat(jdbc.queryForObject("select details from test_user_history where id=1", String.class)).isEqualTo("completed reservation");
    login(regular.getUserName());
  }

  @ParameterizedTest
  @ValueSource(strings = {"{}", "{\"status\":null}", "{\"status\":\"\"}", "{\"status\":\"2\"}", "{\"status\":\"01\"}", "{\"status\":true}", "{\"status\":\"1\",\"role\":\"admin\"}", "{\"status\":\"1\",\"userId\":99}", "{\"status\":\"1\",\"password\":\"changed\"}", "null", "{bad-json}"})
  void invalidBodiesCannotMutateAccounts(String body) throws Exception {
    String token = login(regular.getUserName());
    mvc.perform(put(statusUrl(regular)).header("Authorization", bearer(adminToken))
        .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
    assertThat(users.findById(regular.getUserId()).orElseThrow().getStatus()).isEqualTo("0");
    mvc.perform(get("/getInfo").header("Authorization", bearer(token))).andExpect(status().isOk());
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "-1", "abc", "9223372036854775808"})
  void invalidUserIdsAreRejected(String id) throws Exception {
    mvc.perform(put("/lab/accounts/users/" + id + "/status").header("Authorization", bearer(adminToken))
        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"1\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void unknownUserReturns404AndDeleteIsUnavailable() throws Exception {
    mvc.perform(put("/lab/accounts/users/999999/status").header("Authorization", bearer(adminToken))
        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"1\"}"))
        .andExpect(status().isNotFound());
    mvc.perform(delete("/lab/accounts/users/" + regular.getUserId()).header("Authorization", bearer(adminToken)))
        .andExpect(status().isNotFound());
    assertThat(users.existsById(regular.getUserId())).isTrue();
  }

  @Test
  void publicRegistrationCannotCreateAnAdministratorOrOverrideStatus() throws Exception {
    mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
        .content(json.writeValueAsString(Map.of("username", "injected", "password", PASSWORD, "role", "admin", "status", "0"))))
        .andExpect(status().isBadRequest());
    assertThat(users.findByUserName("injected")).isEmpty();
    mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
        .content(credentials("new_researcher"))).andExpect(status().isOk());
    var created = users.findByUserName("new_researcher").orElseThrow();
    assertThat(created.getRole()).isEqualTo("user");
    assertThat(created.getStatus()).isEqualTo("0");
  }

  @Test
  void ordinaryUserHasNoManagementMenuOrPermissions() throws Exception {
    String token = login(regular.getUserName());
    mvc.perform(get("/getRouters").header("Authorization", bearer(token)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data", hasSize(1)))
        .andExpect(jsonPath("$.data[0].path").value("/profile"));
    mvc.perform(get("/getInfo").header("Authorization", bearer(token)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.roles[0]").value("user"));
    mvc.perform(get("/getRouters").header("Authorization", bearer(adminToken)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data[1].path").value("/system/user"));
  }

  @Test
  void concurrentLoginCannotLeaveAValidSessionAfterDisableCompletes() throws Exception {
    ExecutorService executor = Executors.newFixedThreadPool(2);
    try {
      for (int run = 0; run < 3; run++) {
        change(adminToken, regular, "0").andExpect(status().isOk());
        CountDownLatch start = new CountDownLatch(1);
        Future<MvcResult> login = executor.submit(() -> {
          start.await();
          return mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
              .content(credentials(regular.getUserName()))).andReturn();
        });
        Future<MvcResult> disable = executor.submit(() -> {
          start.await();
          return change(adminToken, regular, "1").andReturn();
        });
        start.countDown();
        assertThat(disable.get(15, TimeUnit.SECONDS).getResponse().getStatus()).isEqualTo(200);
        var result = login.get(15, TimeUnit.SECONDS);
        assertThat(result.getResponse().getStatus()).isIn(200, 401);
        if (result.getResponse().getStatus() == 200)
          assertTokenRejected(json.readTree(result.getResponse().getContentAsString()).get("token").asText());
        assertThat(users.findById(regular.getUserId()).orElseThrow().getStatus()).isEqualTo("1");
        assertThat(sessions.findAll()).noneMatch(s -> s.getUserId().equals(regular.getUserId()));
      }
    } finally {
      executor.shutdownNow();
    }
  }

  private User seed(String name, String role) {
    User user = new User();
    user.setUserName(name);
    user.setNickName(name);
    user.setPassword(passwordHash);
    user.setRole(role);
    return users.saveAndFlush(user);
  }

  private String login(String name) throws Exception {
    var result = mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(credentials(name)))
        .andExpect(status().isOk()).andReturn();
    return json.readTree(result.getResponse().getContentAsString()).get("token").asText();
  }

  private org.springframework.test.web.servlet.ResultActions change(String token, User target, String next) throws Exception {
    return mvc.perform(put(statusUrl(target)).header("Authorization", bearer(token))
        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("status", next))));
  }

  private void assertTokenRejected(String token) throws Exception {
    for (String endpoint : List.of("/getInfo", "/getRouters", "/lab/overview"))
      mvc.perform(get(endpoint).header("Authorization", bearer(token))).andExpect(status().isUnauthorized());
    mvc.perform(post("/logout").header("Authorization", bearer(token))).andExpect(status().isUnauthorized());
  }

  private String credentials(String name) throws Exception {
    return json.writeValueAsString(Map.of("username", name, "password", PASSWORD));
  }

  private static String statusUrl(User target) { return "/lab/accounts/users/" + target.getUserId() + "/status"; }
  private static String bearer(String token) { return "Bearer " + token; }
}
