package com.lab.share.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.repository.SessionRepository;
import com.lab.share.auth.repository.UserRepository;
import com.lab.share.auth.security.CurrentUser;
import jakarta.servlet.Filter;
import jakarta.servlet.ServletException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileIntegrationTest {
  private static final String PROFILE = "/system/user/profile";
  private static final String PASSWORD = "test-password-123";
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper mapper;
  @Autowired UserRepository users;
  @Autowired SessionRepository sessions;
  @Autowired PasswordEncoder encoder;
  @Autowired TransactionTemplate transactions;
  @Autowired WebApplicationContext context;
  private User alice;
  private User bob;
  private String token;

  @BeforeEach
  void setUp() throws Exception {
    sessions.deleteAll();
    users.deleteAll();
    String hash = encoder.encode(PASSWORD);
    alice = createUser("alice", "Alice", "user", hash);
    bob = createUser("bob", "Bob", "user", hash);
    token = login("alice", PASSWORD);
  }

  @Test
  void readsAndPersistsOnlyTheCurrentUser() throws Exception {
    StoredUser before = snapshot(users.findById(alice.getUserId()).orElseThrow());
    StoredUser other = snapshot(users.findById(bob.getUserId()).orElseThrow());
    mvc.perform(get(PROFILE).header("Authorization", bearer(token)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(200))
        .andExpect(jsonPath("$.data.userId").value(alice.getUserId()))
        .andExpect(jsonPath("$.data.userName").value("alice"))
        .andExpect(jsonPath("$.data.nickName").value("Alice"))
        .andExpect(jsonPath("$.data.password").doesNotExist())
        .andExpect(jsonPath("$.data.role").doesNotExist());

    save(token, profile("  爱丽丝  ", "alice@example.com", "13800138000", "1"), 200);
    JsonNode reloaded = read(token);
    assertThat(reloaded.path("nickName").asText()).isEqualTo("爱丽丝");
    assertThat(reloaded.path("email").asText()).isEqualTo("alice@example.com");
    assertThat(reloaded.path("phonenumber").asText()).isEqualTo("13800138000");
    assertThat(reloaded.path("sex").asText()).isEqualTo("1");
    StoredUser after = snapshot(users.findById(alice.getUserId()).orElseThrow());
    assertThat(after.id()).isEqualTo(before.id());
    assertThat(after.username()).isEqualTo(before.username());
    assertThat(after.password()).isEqualTo(before.password());
    assertThat(after.role()).isEqualTo(before.role());
    assertThat(after.status()).isEqualTo(before.status());
    assertThat(after.createdAt()).isEqualTo(before.createdAt());
    assertThat(snapshot(users.findById(bob.getUserId()).orElseThrow())).isEqualTo(other);
    assertThat(read(login("alice", PASSWORD))).isEqualTo(reloaded);
    assertThat(read(login("bob", PASSWORD)).path("nickName").asText()).isEqualTo("Bob");
    mvc.perform(get("/getInfo").header("Authorization", bearer(token)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.user.nickName").value("爱丽丝"))
        .andExpect(jsonPath("$.roles[0]").value("user"));
  }

  @Test
  void supportsAdminAndOptionalContactFieldsWithoutChangingRole() throws Exception {
    User admin = createUser("admin_fixture", "Admin", "admin", encoder.encode(PASSWORD));
    String adminToken = login("admin_fixture", PASSWORD);
    save(adminToken, profile("管理员", "admin@example.com", "13900139000", "0"), 200);
    assertThat(read(adminToken).path("userId").asLong()).isEqualTo(admin.getUserId());
    save(adminToken, profile("管理员", "", "", "2"), 200);
    JsonNode cleared = read(adminToken);
    assertThat(cleared.path("email").asText()).isEmpty();
    assertThat(cleared.path("phonenumber").asText()).isEmpty();
    assertThat(cleared.path("sex").asText()).isEqualTo("2");
    assertThat(users.findById(admin.getUserId()).orElseThrow().getRole()).isEqualTo("admin");
    save(adminToken, Map.of("nickName", "仅姓名"), 200);
    JsonNode optional = read(adminToken);
    assertThat(optional.path("email").asText()).isEmpty();
    assertThat(optional.path("phonenumber").asText()).isEmpty();
    assertThat(optional.path("sex").asText()).isEqualTo("2");
  }

  @ParameterizedTest
  @MethodSource("invalidProfiles")
  void invalidFieldsReturn400AndDoNotWrite(Map<String, Object> body) throws Exception {
    List<StoredUser> before = snapshots();
    save(token, body, 400);
    assertThat(snapshots()).isEqualTo(before);
    assertThat(read(token).path("nickName").asText()).isEqualTo("Alice");
  }

  static Stream<Map<String, Object>> invalidProfiles() {
    List<Map<String, Object>> cases = new ArrayList<>();
    for (String name : List.of("", "   ", "a".repeat(31))) {
      cases.add(profile(name, "", "", "2"));
    }
    Map<String, Object> missingName = profile("Alice", "", "", "2");
    missingName.remove("nickName");
    cases.add(missingName);
    Map<String, Object> nullName = profile("Alice", "", "", "2");
    nullName.put("nickName", null);
    cases.add(nullName);
    for (String email : List.of("not-an-email", "a".repeat(40) + "@example.com")) {
      cases.add(profile("Changed", email, "", "2"));
    }
    for (String phone : List.of("123", "12800138000", "138001380000", "abcdefghijk")) {
      cases.add(profile("Changed", "", phone, "2"));
    }
    for (String sex : List.of("", "3", "female", "-1")) {
      cases.add(profile("Changed", "", "", sex));
    }
    return cases.stream();
  }

  @ParameterizedTest
  @ValueSource(strings = {"role", "status", "userId", "password", "userName", "unknown"})
  void rejectsEveryUnknownWriteField(String field) throws Exception {
    List<StoredUser> before = snapshots();
    Map<String, Object> body = profile("Changed", "", "", "0");
    body.put(field, field.equals("userId") ? bob.getUserId() : "admin");
    save(token, body, 400);
    assertThat(snapshots()).isEqualTo(before);
  }

  @ParameterizedTest
  @ValueSource(strings = {"{}", "null", "[]", "{", "{\"nickName\":\"Changed\"} {}"})
  void rejectsInvalidBodiesWithoutWriting(String json) throws Exception {
    List<StoredUser> before = snapshots();
    mvc.perform(put(PROFILE).header("Authorization", bearer(token))
            .contentType(MediaType.APPLICATION_JSON).content(json))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value(400));
    assertThat(snapshots()).isEqualTo(before);
  }

  @Test
  void requiresAuthenticationForBothProfileMethods() throws Exception {
    List<StoredUser> before = snapshots();
    mvc.perform(get(PROFILE))
        .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
    mvc.perform(put(PROFILE).contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsBytes(profile("Changed", "", "", "2"))))
        .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
    mvc.perform(get(PROFILE).header("Authorization", "Bearer invalid"))
        .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
    save("invalid", profile("Changed", "", "", "2"), 401);
    assertThat(snapshots()).isEqualTo(before);
  }

  @Test
  void keepsRegistrationLoginMenusAndLogoutBehavior() throws Exception {
    mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsBytes(Map.of("username", "New_User", "password", PASSWORD))))
        .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
    assertThat(users.findByUserName("new_user").orElseThrow().getRole()).isEqualTo("user");
    String newToken = login("NEW_USER", PASSWORD);
    mvc.perform(get("/getRouters").header("Authorization", bearer(newToken)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].path").value("/profile"))
        .andExpect(jsonPath("$.data.length()").value(1));
    mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsBytes(Map.of("username", "alice", "password", "wrong"))))
        .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
    mvc.perform(post("/logout").header("Authorization", bearer(newToken)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
    mvc.perform(get(PROFILE).header("Authorization", bearer(newToken)))
        .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
    save(newToken, profile("Changed", "", "", "2"), 401);
    mvc.perform(get("/getInfo").header("Authorization", bearer(newToken)))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void disabledAccountsCannotUseExistingTokenOrLogin() throws Exception {
    disableAlice();
    List<StoredUser> before = snapshots();
    mvc.perform(get(PROFILE).header("Authorization", bearer(token)))
        .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
    save(token, profile("Changed", "", "", "2"), 401);
    mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsBytes(Map.of("username", "alice", "password", PASSWORD))))
        .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
    assertThat(snapshots()).isEqualTo(before);
  }

  @Test
  void rereadsDisabledStatusUnderTheRowLockAfterAuthentication() throws Exception {
    CountDownLatch authenticated = new CountDownLatch(1);
    CountDownLatch resume = new CountDownLatch(1);
    // Place the barrier after the real Bearer filter, before the controller transaction.
    Filter barrier = (request, response, chain) -> {
      assertThat(org.springframework.security.core.context.SecurityContextHolder.getContext()
          .getAuthentication().getPrincipal()).isInstanceOf(CurrentUser.class);
      authenticated.countDown();
      try {
        if (!resume.await(10, TimeUnit.SECONDS)) throw new ServletException("Race test timed out");
      } catch (InterruptedException ex) {
        Thread.currentThread().interrupt();
        throw new ServletException(ex);
      }
      chain.doFilter(request, response);
    };
    MockMvc raceMvc = MockMvcBuilders.webAppContextSetup(context)
        .addFilters(context.getBean("springSecurityFilterChain", Filter.class), barrier).build();
    ExecutorService worker = Executors.newSingleThreadExecutor();
    try {
      Future<?> update = worker.submit(() -> {
        try {
          raceMvc.perform(put(PROFILE).header("Authorization", bearer(token))
                  .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(
                      profile("Must not persist", "changed@example.com", "13900139000", "1"))))
              .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
        } catch (Exception ex) {
          throw new RuntimeException(ex);
        }
      });
      assertThat(authenticated.await(10, TimeUnit.SECONDS)).isTrue();
      disableAlice();
      List<StoredUser> disabled = snapshots();
      resume.countDown();
      update.get(10, TimeUnit.SECONDS);
      assertThat(snapshots()).isEqualTo(disabled);
      assertThat(users.findById(alice.getUserId()).orElseThrow().getStatus()).isEqualTo("1");
    } finally {
      resume.countDown();
      worker.shutdownNow();
      assertThat(worker.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
    }
  }

  private void disableAlice() {
    transactions.executeWithoutResult(tx -> {
      users.lockById(alice.getUserId()).orElseThrow().setStatus("1");
      sessions.revokeUser(alice.getUserId());
    });
  }

  private User createUser(String name, String nickname, String role, String hash) {
    User user = new User();
    user.setUserName(name);
    user.setNickName(nickname);
    user.setRole(role);
    user.setPassword(hash);
    return users.saveAndFlush(user);
  }

  private String login(String name, String password) throws Exception {
    byte[] body = mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsBytes(Map.of("username", name, "password", password))))
        .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
        .andReturn().getResponse().getContentAsByteArray();
    return mapper.readTree(body).path("token").asText();
  }

  private void save(String authToken, Map<String, Object> body, int expected) throws Exception {
    mvc.perform(put(PROFILE).header("Authorization", bearer(authToken))
            .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(body)))
        .andExpect(status().is(expected)).andExpect(jsonPath("$.code").value(expected));
  }

  private JsonNode read(String authToken) throws Exception {
    byte[] body = mvc.perform(get(PROFILE).header("Authorization", bearer(authToken)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
        .andReturn().getResponse().getContentAsByteArray();
    return mapper.readTree(body).path("data");
  }

  private static String bearer(String authToken) {
    return "Bearer " + authToken;
  }

  private static Map<String, Object> profile(String name, String email, String phone, String sex) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("nickName", name);
    body.put("email", email);
    body.put("phonenumber", phone);
    body.put("sex", sex);
    return body;
  }

  private List<StoredUser> snapshots() {
    return users.findAllByOrderByUserIdAsc().stream().map(ProfileIntegrationTest::snapshot).toList();
  }

  private static StoredUser snapshot(User user) {
    return new StoredUser(user.getUserId(), user.getUserName(), user.getPassword(), user.getNickName(),
        user.getEmail(), user.getPhonenumber(), user.getSex(), user.getRole(), user.getStatus(),
        user.getCreatedAt(), user.getUpdatedAt());
  }

  private record StoredUser(Long id, String username, String password, String nickname, String email,
      String phone, String sex, String role, String status, Instant createdAt, Instant updatedAt) {}
}
