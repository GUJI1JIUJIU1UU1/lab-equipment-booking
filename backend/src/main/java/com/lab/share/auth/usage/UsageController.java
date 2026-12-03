package com.lab.share.auth.usage;

import com.fasterxml.jackson.databind.JsonNode;
import com.lab.share.auth.exception.ApiException;
import com.lab.share.auth.security.CurrentUser;
import com.lab.share.auth.usage.UsageDtos.Response;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/lab/usage")
@PreAuthorize("hasRole('USER')")
public class UsageController {
  private final UsageService service;
  public UsageController(UsageService service) { this.service = service; }
  @GetMapping("/by-reservation/{reservationId}")
  public Response find(@AuthenticationPrincipal CurrentUser user, @Positive @PathVariable long reservationId) {
    return Response.ok(service.find(user.userId(), reservationId));
  }
  @PostMapping("/start/{reservationId}")
  public Response start(@AuthenticationPrincipal CurrentUser user, @Positive @PathVariable long reservationId,
      @RequestBody(required = false) JsonNode input) {
    if (input != null && (!input.isObject() || !input.isEmpty())) throw new ApiException(400, "请求包含非法字段或类型");
    return Response.ok(service.start(user.userId(), reservationId));
  }
  @PostMapping("/{usageId}/finish")
  public Response finish(@AuthenticationPrincipal CurrentUser user, @Positive @PathVariable long usageId,
      @RequestBody JsonNode input) {
    if (!input.isObject() || input.size() > (input.has("notes") ? 1 : 0)) throw new ApiException(400, "请求包含非法字段或类型");
    String notes = "";
    if (input.has("notes")) {
      if (!input.get("notes").isTextual()) throw new ApiException(400, "请求包含非法字段或类型");
      notes = input.get("notes").textValue();
      if (notes.codePointCount(0, notes.length()) > 1000) throw new ApiException(400, "备注最多1000字符");
    }
    return Response.ok(service.finish(user.userId(), usageId, notes));
  }
}
