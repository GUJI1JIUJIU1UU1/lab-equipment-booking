package com.lab.share.auth.controller;

import com.lab.share.auth.dto.ApiResponse;
import com.lab.share.auth.dto.AuthDtos.*;
import com.lab.share.auth.security.*;
import com.lab.share.auth.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
public class AuthController {
  private final AuthService service;
  private final TokenService tokens;

  public AuthController(AuthService service, TokenService tokens) {
    this.service = service;
    this.tokens = tokens;
  }

  @PostMapping("/login")
  public Map<String, Object> login(@Valid @RequestBody LoginInput input) {
    return Map.of("code", 200, "msg", "登录成功", "token", service.login(input));
  }

  @PostMapping("/register")
  public ApiResponse<Void> register(@Valid @RequestBody RegisterInput input) {
    service.register(input);
    return ApiResponse.ok("注册成功");
  }

  @GetMapping("/captchaImage")
  public Map<String, Object> captcha() {
    return Map.of("code", 200, "msg", "操作成功", "captchaEnabled", false);
  }

  @PostMapping("/logout")
  public ApiResponse<Void> logout(@AuthenticationPrincipal CurrentUser user) {
    tokens.revoke(user.token());
    return ApiResponse.ok("退出成功");
  }

  @GetMapping("/getInfo")
  public Map<String, Object> info(@AuthenticationPrincipal CurrentUser user) {
    return Map.of(
        "code",
        200,
        "msg",
        "操作成功",
        "user",
        service.profile(user.userId()),
        "roles",
        List.of(user.role()),
        "permissions",
        permissions(user));
  }

  @GetMapping("/getRouters")
  public ApiResponse<List<Map<String, Object>>> routers(@AuthenticationPrincipal CurrentUser user) {
    List<Map<String, Object>> menus = new ArrayList<>();
    menus.add(menu("Profile", "/profile", "profile/index", "个人资料"));
    if (user.isAdmin()) menus.add(menu("User", "/system/user", "system/user/index", "用户管理"));
    return ApiResponse.ok("操作成功", menus);
  }

  @GetMapping("/lab/overview")
  public ApiResponse<Map<String, String>> overview(@AuthenticationPrincipal CurrentUser user) {
    return ApiResponse.ok("操作成功", Map.of("projectName", "实验室共享设备预约与使用管理系统", "role", user.role()));
  }

  @GetMapping("/lab/accounts/users")
  @PreAuthorize("hasRole('ADMIN')")
  public ApiResponse<List<ManagedUserView>> managed() {
    return ApiResponse.ok("操作成功", service.managed());
  }

  @PutMapping("/lab/accounts/users/{userId}/status")
  @PreAuthorize("hasRole('ADMIN')")
  public ApiResponse<Void> status(
      @PathVariable @Positive long userId, @Valid @RequestBody StatusInput input) {
    service.updateStatus(userId, input.status());
    return ApiResponse.ok("状态更新成功");
  }

  @GetMapping("/system/user/profile")
  public ApiResponse<UserView> profile(@AuthenticationPrincipal CurrentUser user) {
    return ApiResponse.ok("操作成功", service.profile(user.userId()));
  }

  @PutMapping("/system/user/profile")
  public ApiResponse<Void> profile(
      @Valid @RequestBody ProfileInput input, @AuthenticationPrincipal CurrentUser user) {
    service.updateProfile(user.userId(), input);
    return ApiResponse.ok("资料更新成功");
  }

  private List<String> permissions(CurrentUser user) {
    return user.isAdmin()
        ? List.of("*:*:*")
        : List.of(
            "system:user:profile",
            "lab:equipment:query",
            "lab:reservation:create",
            "lab:reservation:mine",
            "lab:usage:own");
  }

  private Map<String, Object> menu(String name, String path, String component, String title) {
    return Map.of(
        "name", name, "path", path, "component", component, "meta", Map.of("title", title));
  }
}
