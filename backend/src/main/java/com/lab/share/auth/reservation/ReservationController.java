package com.lab.share.auth.reservation;

import com.lab.share.auth.dto.ApiResponse;
import com.lab.share.auth.reservation.ReservationDtos.CreateInput;
import com.lab.share.auth.reservation.ReservationDtos.Reservation;
import com.lab.share.auth.reservation.ReservationDtos.ReviewInput;
import com.lab.share.auth.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

@RestController
@Validated
@RequestMapping("/lab/reservations")
@PreAuthorize("hasAnyRole('ADMIN','USER')")
public class ReservationController {
  private final ReservationService service;

  public ReservationController(ReservationService service) {
    this.service = service;
  }

  @PostMapping
  @PreAuthorize("hasRole('USER')")
  public ApiResponse<Reservation> create(
      @AuthenticationPrincipal CurrentUser user,
      @Valid @RequestBody CreateInput input) {
    Reservation reservation = service.create(user.userId(), input);
    return ApiResponse.ok("预约提交成功", reservation);
  }

  @GetMapping("/mine")
  public ApiResponse<List<Reservation>> mine(@AuthenticationPrincipal CurrentUser user) {
    return ApiResponse.ok("查询我的预约成功", service.findMine(user.userId()));
  }

  @PostMapping("/{reservationId}/cancel")
  @PreAuthorize("hasRole('USER')")
  public ApiResponse<Reservation> cancel(
      @AuthenticationPrincipal CurrentUser user,
      @Positive @PathVariable long reservationId) {
    return ApiResponse.ok("预约取消成功", service.cancel(user.userId(), reservationId));
  }

  @GetMapping("/{reservationId}")
  public ApiResponse<Reservation> detail(
      @AuthenticationPrincipal CurrentUser user, @PathVariable long reservationId) {
    return ApiResponse.ok(
        "查询预约详情成功", service.findById(user.userId(), user.isAdmin(), reservationId));
  }

  @GetMapping("/pending")
  @PreAuthorize("hasRole('ADMIN')")
  public ApiResponse<List<Reservation>> pending() {
    return ApiResponse.ok("查询待审批预约成功", service.findPending());
  }

  @GetMapping
  @PreAuthorize("hasRole('ADMIN')")
  public ApiResponse<List<Reservation>> all(
      @RequestParam(value = "status", required = false) String status) {
    return ApiResponse.ok("查询预约总览成功", service.findForAdmin(status));
  }

  @PutMapping("/{reservationId}/review")
  @PreAuthorize("hasRole('ADMIN')")
  public ApiResponse<Reservation> review(
      @AuthenticationPrincipal CurrentUser user,
      @Positive @PathVariable long reservationId,
      @RequestBody ReviewInput input) {
    return ApiResponse.ok("预约审批成功", service.review(user.userId(), reservationId, input));
  }
}
