package com.lab.share.auth.equipment;

import com.lab.share.auth.dto.ApiResponse;
import com.lab.share.auth.equipment.EquipmentDtos.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/lab/equipment")
@Validated
@PreAuthorize("hasAnyRole('ADMIN','USER')")
public class EquipmentController {
  private final EquipmentService service;
  public EquipmentController(EquipmentService service) { this.service=service; }
  @GetMapping
  public ApiResponse<List<Equipment>> list(@RequestParam(required=false) @Size(max=100) String q,
      @RequestParam(required=false) String status) { return ok(service.list(q,status)); }
  @GetMapping("/{equipmentId}")
  public ApiResponse<Equipment> detail(@PathVariable @Positive long equipmentId) { return ok(service.detail(equipmentId)); }
  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  public ApiResponse<Equipment> create(@Valid @RequestBody CreateInput input) { return ok(service.create(input)); }
  @PutMapping("/{equipmentId}")
  @PreAuthorize("hasRole('ADMIN')")
  public ApiResponse<Equipment> edit(@PathVariable @Positive long equipmentId,@Valid @RequestBody EditInput input) {
    return ok(service.edit(equipmentId,input));
  }
  @PutMapping("/{equipmentId}/status")
  @PreAuthorize("hasRole('ADMIN')")
  public ApiResponse<Equipment> status(@PathVariable @Positive long equipmentId,@Valid @RequestBody StatusInput input) {
    return ok(service.status(equipmentId,Status.valueOf(input.status())));
  }
  @GetMapping("/{equipmentId}/availability")
  public ApiResponse<Availability> availability(@PathVariable @Positive long equipmentId,
      @RequestParam @Pattern(regexp="\\d{4}-\\d{2}-\\d{2}") String date) {
    try { return ok(service.availability(equipmentId,LocalDate.parse(date))); }
    catch (java.time.format.DateTimeParseException e) { throw new com.lab.share.auth.exception.ApiException(400,"日期格式必须为YYYY-MM-DD"); }
  }
  private <T> ApiResponse<T> ok(T data) { return ApiResponse.ok("操作成功",data); }
}
