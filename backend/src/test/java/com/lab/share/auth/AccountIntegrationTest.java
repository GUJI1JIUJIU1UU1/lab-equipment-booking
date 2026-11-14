package com.lab.share.auth;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.*;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.repository.*;
import com.lab.share.auth.security.TokenService;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountIntegrationTest {
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired UserRepository users;
  @Autowired SessionRepository sessions;
  @Autowired PasswordEncoder encoder;
  @Autowired TokenService tokens;
  @Autowired JdbcTemplate jdbc;
  private final String password = "Test-only-password-91";
  private Long adminId;

  @BeforeEach
  void clean() {
    sessions.deleteAll();
    users.deleteAll();
    User admin = new User();
    admin.setUserName("admin_test");
    admin.setNickName("测试管理员");
    admin.setRole("admin");
    admin.setPassword(encoder.encode(password));
    adminId = users.saveAndFlush(admin).getUserId();
  }

  @Test
  void registrationHashesPasswordRejectsDuplicateAndPrivilegeInjection() throws Exception {
    register("alice");
    User alice = users.findByUserName("alice").orElseThrow();
    assertThat(alice.getRole()).isEqualTo("user");
    assertThat(alice.getPassword()).isNotEqualTo(password);
    assertThat(encoder.matches(password, alice.getPassword())).isTrue();
    send(post("/register"), Map.of("username", "ALICE", "password", password))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value(409));
    for (String field : List.of("role", "roles", "status", "userId", "isAdmin")) {
      var body = new HashMap<String, Object>();
      body.put("username", "intruder");
      body.put("password", password);
      body.put(field, "admin");
      send(post("/register"), body).andExpect(status().isBadRequest());
    }
    assertThat(users.findByUserName("intruder")).isEmpty();
    send(post("/register"), Map.of("username", "bad user", "password", "short"))
        .andExpect(status().isBadRequest());
    send(post("/register"), Map.of("username", "multibyte", "password", "密".repeat(30)))
        .andExpect(status().isBadRequest());
  }

  @Test
  void wrongPasswordUnknownUserMissingAndForgedTokensAreRejected() throws Exception {
    register("alice");
    send(post("/login"), Map.of("username", "alice", "password", "wrong"))
        .andExpect(status().isUnauthorized());
    send(post("/login"), Map.of("username", "unknown", "password", password))
        .andExpect(status().isUnauthorized());
    mvc.perform(get("/getInfo"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(401));
    mvc.perform(get("/getInfo").header("Authorization", "Bearer forged"))
        .andExpect(status().isUnauthorized());
    mvc.perform(get("/getInfo").header("Authorization", "Basic abc"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void logoutRevokesOnlyCurrentSessionAndStoresOnlyDigest() throws Exception {
    register("alice");
    String first = login("alice"), second = login("alice");
    assertThat(first.split("\\.")).hasSize(3);
    var stored = jdbc.queryForList("select token_hash from auth_session", String.class);
    assertThat(stored).allMatch(hash -> hash.length() == 64).doesNotContain(first);
    mvc.perform(post("/logout").header("Authorization", bearer(first))).andExpect(status().isOk());
    mvc.perform(get("/getInfo").header("Authorization", bearer(first)))
        .andExpect(status().isUnauthorized());
    mvc.perform(get("/getInfo").header("Authorization", bearer(second)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.roles[0]").value("user"))
        .andExpect(jsonPath("$.user.password").doesNotExist());
  }

  @Test
  void expiredOrTamperedTokenCannotAuthenticate() throws Exception {
    register("alice");
    String token = login("alice");
    jdbc.update("update auth_session set expires_at = TIMESTAMP '2000-01-01 00:00:00'");
    mvc.perform(get("/getInfo").header("Authorization", bearer(token)))
        .andExpect(status().isUnauthorized());
    String tampered = token.substring(0, token.lastIndexOf('.') + 1) + "A".repeat(43);
    mvc.perform(get("/getInfo").header("Authorization", bearer(tampered)))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void profileOnlyChangesAuthenticatedUsersAllowedFieldsAndPersists() throws Exception {
    register("alice");
    register("bob");
    String token = login("alice");
    send(
            put("/system/user/profile").header("Authorization", bearer(token)),
            Map.of(
                "nickName",
                "张同学",
                "email",
                "alice@example.test",
                "phonenumber",
                "13800138000",
                "sex",
                "1"))
        .andExpect(status().isOk());
    mvc.perform(get("/system/user/profile").header("Authorization", bearer(token)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.nickName").value("张同学"))
        .andExpect(jsonPath("$.data.email").value("alice@example.test"));
    assertThat(users.findByUserName("bob").orElseThrow().getNickName()).isEqualTo("bob");
    for (var body :
        List.of(
            Map.of("nickName", " "),
            Map.of("nickName", "张", "email", "invalid"),
            Map.of("nickName", "张", "phonenumber", "abcdefghijk"),
            Map.of("nickName", "张", "sex", "3"),
            Map.of("nickName", "张", "role", "admin"),
            Map.of("nickName", "张", "userId", "123"),
            Map.of("nickName", "张", "status", "1"),
            Map.of("nickName", "张", "password", "x"))) {
      send(put("/system/user/profile").header("Authorization", bearer(token)), body)
          .andExpect(status().isBadRequest());
    }
    assertThat(users.findByUserName("alice").orElseThrow().getRole()).isEqualTo("user");
  }

  @Test
  void onlyAdminManagesUsersAndAdminCannotBeDisabled() throws Exception {
    register("alice");
    String token = login("alice"), admin = login("admin_test");
    mvc.perform(get("/lab/accounts/users").header("Authorization", bearer(token)))
        .andExpect(status().isForbidden());
    send(
            put("/lab/accounts/users/" + adminId + "/status")
                .header("Authorization", bearer(token)),
            Map.of("status", "1"))
        .andExpect(status().isForbidden());
    mvc.perform(get("/lab/accounts/users").header("Authorization", bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.length()").value(2))
        .andExpect(jsonPath("$.data[0].password").doesNotExist());
    send(
            put("/lab/accounts/users/" + adminId + "/status")
                .header("Authorization", bearer(admin)),
            Map.of("status", "1"))
        .andExpect(status().isForbidden());
    send(
            put("/lab/accounts/users/999999/status").header("Authorization", bearer(admin)),
            Map.of("status", "0"))
        .andExpect(status().isNotFound());
    send(
            put("/lab/accounts/users/" + adminId + "/status")
                .header("Authorization", bearer(admin)),
            Map.of("status", "9"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void disablingRevokesAllTokensAndReenableRequiresNewLoginWithoutDeletingHistory()
      throws Exception {
    register("alice");
    String token = login("alice"), other = login("alice"), admin = login("admin_test");
    long id = users.findByUserName("alice").orElseThrow().getUserId();
    String url = "/lab/accounts/users/" + id + "/status";
    send(put(url).header("Authorization", bearer(admin)), Map.of("status", "1"))
        .andExpect(status().isOk());
    mvc.perform(get("/getInfo").header("Authorization", bearer(token)))
        .andExpect(status().isUnauthorized());
    send(post("/login"), Map.of("username", "alice", "password", password))
        .andExpect(status().isUnauthorized());
    send(put(url).header("Authorization", bearer(admin)), Map.of("status", "0"))
        .andExpect(status().isOk());
    mvc.perform(get("/getInfo").header("Authorization", bearer(other)))
        .andExpect(status().isUnauthorized());
    String fresh = login("alice");
    mvc.perform(get("/getInfo").header("Authorization", bearer(fresh))).andExpect(status().isOk());
    assertThat(users.findById(id)).isPresent();
    // B/C/D reference this stable ID: disabling never deletes the account row.
    assertThat(users.findByUserName("alice").orElseThrow().getUserId()).isEqualTo(id);
  }

  @Test
  void publicConfigurationAndRoleMenusHaveContractShapes() throws Exception {
    mvc.perform(get("/lab/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
    mvc.perform(get("/captchaImage"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.captchaEnabled").value(false));
    register("alice");
    String user = login("alice"), admin = login("admin_test");
    mvc.perform(get("/getRouters").header("Authorization", bearer(user)))
        .andExpect(jsonPath("$.data.length()").value(1));
    mvc.perform(get("/getRouters").header("Authorization", bearer(admin)))
        .andExpect(jsonPath("$.data.length()").value(2));
    mvc.perform(get("/lab/overview").header("Authorization", bearer(user)))
        .andExpect(jsonPath("$.data.role").value("user"));
  }

  @Test
  void everyProtectedAccountEndpointRequiresAuthentication() throws Exception {
    for (var request :
        List.of(
            get("/getInfo"),
            get("/getRouters"),
            get("/system/user/profile"),
            put("/system/user/profile"),
            get("/lab/accounts/users"),
            put("/lab/accounts/users/1/status"),
            get("/lab/overview"),
            post("/logout"))) {
      mvc.perform(request)
          .andExpect(status().isUnauthorized())
          .andExpect(jsonPath("$.code").value(401));
    }
  }

  @Test
  void malformedJsonAndInvalidIdsReturn400RatherThan500() throws Exception {
    mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content("{bad"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value(400));
    String admin = login("admin_test");
    send(
            put("/lab/accounts/users/not-a-number/status").header("Authorization", bearer(admin)),
            Map.of("status", "1"))
        .andExpect(status().isBadRequest());
    send(
            put("/lab/accounts/users/0/status").header("Authorization", bearer(admin)),
            Map.of("status", "1"))
        .andExpect(status().isBadRequest());
    mvc.perform(get("/missing").header("Authorization", bearer(admin)))
        .andExpect(status().isNotFound());
  }

  @Test
  void simultaneousRegistrationStillCreatesOnlyOneAccount() throws Exception {
    var pool = Executors.newFixedThreadPool(4);
    var ready = new CountDownLatch(4);
    var start = new CountDownLatch(1);
    try {
      List<Future<Integer>> requests = new ArrayList<>();
      for (int i = 0; i < 4; i++)
        requests.add(
            pool.submit(
                () -> {
                  ready.countDown();
                  start.await(10, TimeUnit.SECONDS);
                  return send(
                          post("/register"), Map.of("username", "same_name", "password", password))
                      .andReturn()
                      .getResponse()
                      .getStatus();
                }));
      assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
      start.countDown();
      var statuses = new ArrayList<Integer>();
      for (var request : requests) statuses.add(request.get(30, TimeUnit.SECONDS));
      assertThat(statuses).containsExactlyInAnyOrder(200, 409, 409, 409);
      assertThat(users.findAll().stream().filter(u -> u.getUserName().equals("same_name")).count())
          .isEqualTo(1);
    } finally {
      pool.shutdownNow();
    }
  }

  private void register(String username) throws Exception {
    send(post("/register"), Map.of("username", username, "password", password))
        .andExpect(status().isOk());
  }

  private String login(String username) throws Exception {
    var response =
        send(post("/login"), Map.of("username", username, "password", password))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return json.readTree(response).path("token").asText();
  }

  private ResultActions send(MockHttpServletRequestBuilder request, Object body) throws Exception {
    return mvc.perform(
        request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
  }

  private String bearer(String token) {
    return "Bearer " + token;
  }
}
