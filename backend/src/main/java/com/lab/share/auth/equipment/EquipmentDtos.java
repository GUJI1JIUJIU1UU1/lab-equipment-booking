package com.lab.share.auth.equipment;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class EquipmentDtos {
  private EquipmentDtos() {}
  public record CreateInput(@NotBlank @Size(max=32) String code,
      @NotBlank @Size(max=100) String name, @NotBlank @Size(max=100) String location,
      @Size(max=2000) String description) {}
  public record EditInput(@NotBlank @Size(max=100) String name,
      @NotBlank @Size(max=100) String location, @Size(max=2000) String description) {}
  public record StatusInput(@NotNull @Pattern(regexp="AVAILABLE|MAINTENANCE") String status) {}
  public enum Status { AVAILABLE, MAINTENANCE }
  public record Equipment(long equipmentId, String code, String name, String location,
      String description, Status status) {}
  public record Slot(Instant slotStart, Instant slotEnd, String state) {}
  public record Availability(long equipmentId, LocalDate date, String timezone,
      Instant serverNow, List<Slot> slots) {}
}
