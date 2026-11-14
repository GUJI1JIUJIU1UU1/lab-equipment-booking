package com.lab.share.auth.service;

import com.lab.share.auth.dto.AuthDtos.*;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.exception.ApiException;
import com.lab.share.auth.repository.*;
import com.lab.share.auth.security.TokenService;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
  private final UserRepository users;
  private final SessionRepository sessions;
  private final PasswordEncoder encoder;
  private final TokenService tokens;
  private final String dummyHash;

  public AuthService(
      UserRepository users,
      SessionRepository sessions,
      PasswordEncoder encoder,
      TokenService tokens) {
    this.users = users;
    this.sessions = sessions;
    this.encoder = encoder;
    this.tokens = tokens;
    this.dummyHash = encoder.encode(UUID.randomUUID().toString());
  }

  @Transactional
  public void register(RegisterInput input) {
    // MySQL's default collation is case-insensitive; normalize in every environment.
    String username = input.username().toLowerCase(Locale.ROOT);
    if (input.password().getBytes(StandardCharsets.UTF_8).length > 72)
      throw new ApiException(400, "密码的UTF-8长度不能超过72字节");
    if (users.existsByUserName(username)) throw usernameConflict();
    User user = new User();
    user.setUserName(username);
    user.setPassword(encoder.encode(input.password()));
    user.setNickName(input.username());
    user.setRole("user");
    user.setStatus("0");
    try {
      users.saveAndFlush(user);
    } catch (DataIntegrityViolationException ex) {
      // Only this named username constraint is a username conflict.
      String cause =
          String.valueOf(ex.getMostSpecificCause().getMessage()).toLowerCase(Locale.ROOT);
      if (cause.contains("uk_sys_user_username")) throw usernameConflict();
      throw ex;
    }
  }

  @Transactional
  public String login(LoginInput input) {
    String name = input.username().trim().toLowerCase(Locale.ROOT);
    if (input.password().getBytes(StandardCharsets.UTF_8).length > 72)
      throw new ApiException(401, "用户名或密码错误");
    // Read and lock together, avoiding a previously cached user snapshot.
    User user = users.lockByUserName(name).orElse(null);
    if (user == null) {
      encoder.matches(input.password(), dummyHash);
      throw new ApiException(401, "用户名或密码错误");
    }
    // Same row lock as status changes: disabling cannot race with session issuance.
    if (!encoder.matches(input.password(), user.getPassword()))
      throw new ApiException(401, "用户名或密码错误");
    if (!"0".equals(user.getStatus())) throw new ApiException(401, "账号已停用");
    return tokens.issue(user);
  }

  @Transactional(readOnly = true)
  public UserView profile(long userId) {
    return view(requireUser(userId));
  }

  @Transactional
  public void updateProfile(long userId, ProfileInput input) {
    // Reload under lock: saving a detached authentication entity could restore an old status.
    User user = users.lockById(userId).orElseThrow(() -> new ApiException(404, "用户不存在"));
    if (!"0".equals(user.getStatus())) throw new ApiException(401, "账号已停用");
    user.setNickName(input.nickName().trim());
    user.setEmail(value(input.email()));
    user.setPhonenumber(value(input.phonenumber()));
    user.setSex(input.sex() == null ? "2" : input.sex());
  }

  @Transactional(readOnly = true)
  public List<ManagedUserView> managed() {
    return users.findAllByOrderByUserIdAsc().stream()
        .map(
            u ->
                new ManagedUserView(
                    u.getUserId(), u.getUserName(), u.getNickName(), u.getStatus(), u.getRole()))
        .toList();
  }

  @Transactional
  public void updateStatus(long id, String status) {
    User user = users.lockById(id).orElseThrow(() -> new ApiException(404, "用户不存在"));
    if ("admin".equals(user.getRole())) throw new ApiException(403, "管理员账号受保护");
    user.setStatus(status);
    // Deletion happens in the same transaction; re-enabling never revives old tokens.
    if ("1".equals(status)) sessions.revokeUser(id);
  }

  private User requireUser(long id) {
    return users.findById(id).orElseThrow(() -> new ApiException(404, "用户不存在"));
  }

  private UserView view(User u) {
    return new UserView(
        u.getUserId(),
        u.getUserName(),
        u.getNickName(),
        value(u.getEmail()),
        value(u.getPhonenumber()),
        u.getSex(),
        u.getStatus());
  }

  private static String value(String text) {
    return text == null ? "" : text.trim();
  }

  private static ApiException usernameConflict() {
    return new ApiException(409, "用户名已存在", "USERNAME_CONFLICT");
  }
}
