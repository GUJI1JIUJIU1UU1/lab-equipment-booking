package com.lab.share.auth.controller;

import com.lab.share.auth.dto.ApiResponse;
import com.lab.share.auth.dto.AuthDtos.ManagedUserView;
import com.lab.share.auth.dto.AuthDtos.StatusInput;
import com.lab.share.auth.service.UserManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/system/user")
@Validated
public class UserManagementController {
  private final UserManagementService service;

  public UserManagementController(UserManagementService service) {
    this.service = service;
  }

  @GetMapping("/list")
  public ApiResponse<List<ManagedUserView>> list() {
    return ApiResponse.ok("操作成功", service.list());
  }

  @PutMapping("/{userId}/status")
  public ApiResponse<ManagedUserView> changeStatus(
      @PathVariable @Positive long userId, @Valid @RequestBody StatusInput input) {
    return ApiResponse.ok(
        "0".equals(input.status()) ? "账号已启用" : "账号已停用", service.changeStatus(userId, input.status()));
  }
}
