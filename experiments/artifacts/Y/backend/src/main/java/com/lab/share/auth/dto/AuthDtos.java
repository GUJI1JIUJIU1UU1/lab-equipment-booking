package com.lab.share.auth.dto;

import jakarta.validation.constraints.*;

public final class AuthDtos {
  private AuthDtos() {}

  public record LoginInput(
      @NotBlank @Size(max = 64) String username,
      @NotBlank @Size(max = 100) String password,
      @Size(max = 100) String code,
      @Size(max = 100) String uuid) {}

  // Registration policy is separate from login, so wrong short passwords still yield 401.
  // A 30-character limit keeps the initial display name within the shared profile model.
  public record RegisterInput(
      @NotBlank @Pattern(regexp = "[A-Za-z0-9_]{3,30}", message = "必须为3～30位字母、数字或下划线")
          String username,
      @NotBlank @Size(min = 8, max = 64) String password,
      @Size(max = 100) String code,
      @Size(max = 100) String uuid) {}

  public record ProfileInput(
      @NotBlank @Size(max = 30) String nickName,
      @Email @Size(max = 50) String email,
      @Pattern(regexp = "^$|^1[3-9][0-9]{9}$", message = "请输入有效的11位手机号码") String phonenumber,
      @Pattern(regexp = "[012]") String sex) {}

  public record StatusInput(@NotBlank @Pattern(regexp = "[01]") String status) {}

  public record UserView(
      Long userId,
      String userName,
      String nickName,
      String email,
      String phonenumber,
      String sex,
      String status) {}

  public record ManagedUserView(
      Long userId, String userName, String nickName, String status, String role) {}
}
