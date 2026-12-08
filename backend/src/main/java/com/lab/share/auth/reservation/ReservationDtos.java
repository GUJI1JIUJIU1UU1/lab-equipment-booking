package com.lab.share.auth.reservation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;

public final class ReservationDtos {
  private ReservationDtos() {}

  public record CreateInput(
      @NotNull @Positive Long equipmentId,
      @NotNull Instant slotStart,
      @NotBlank String purpose) {}

  public record ReviewInput(String action, String reason) {}

  public record Reservation(
      long reservationId,
      String equipmentName,
      String applicantName,
      Instant slotStart,
      Instant slotEnd,
      String purpose,
      String status,
      String reviewReason) {}
}
