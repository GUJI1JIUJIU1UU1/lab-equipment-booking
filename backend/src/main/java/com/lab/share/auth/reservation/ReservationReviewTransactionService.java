package com.lab.share.auth.reservation;

import com.lab.share.auth.exception.ApiException;
import com.lab.share.auth.reservation.ReservationRepository.ReviewRow;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationReviewTransactionService {
  public enum ReviewOutcome {
    SUCCESS,
    EXPIRED_CONFLICT,
    EQUIPMENT_UNAVAILABLE,
    STATUS_CONFLICT
  }

  private final ReservationRepository repository;
  private final Clock clock;

  public ReservationReviewTransactionService(ReservationRepository repository, Clock clock) {
    this.repository = repository;
    this.clock = clock;
  }

  @Transactional
  public ReviewOutcome review(
      long reviewerId, long reservationId, long equipmentId, String action, String reason) {
    var equipment =
        repository
            .lockEquipment(equipmentId)
            .orElseThrow(() -> new ApiException(404, "设备不存在"));
    ReviewRow row =
        repository
            .lockReviewById(reservationId)
            .orElseThrow(() -> new ApiException(404, "预约不存在"));

    Instant now = clock.instant();
    String targetStatus = "APPROVE".equals(action) ? "APPROVED" : "REJECTED";
    if (targetStatus.equals(row.status())) {
      return ReviewOutcome.SUCCESS;
    }
    if (!"PENDING".equals(row.status())) {
      return ReviewOutcome.STATUS_CONFLICT;
    }
    if (!row.slotStart().isAfter(now)) {
      int updated = repository.expirePending(reservationId, now);
      return updated == 1
          ? ReviewOutcome.EXPIRED_CONFLICT
          : outcomeAfterConcurrentUpdate(reservationId, now, targetStatus);
    }
    if ("APPROVE".equals(action) && !"AVAILABLE".equals(equipment.status())) {
      return ReviewOutcome.EQUIPMENT_UNAVAILABLE;
    }

    int updated =
        "APPROVE".equals(action)
            ? repository.approve(reservationId, reviewerId, now)
            : repository.reject(reservationId, reason, reviewerId, now);
    return updated == 1
        ? ReviewOutcome.SUCCESS
        : outcomeAfterConcurrentUpdate(reservationId, now, targetStatus);
  }

  private ReviewOutcome outcomeAfterConcurrentUpdate(
      long reservationId, Instant now, String targetStatus) {
    ReviewRow current =
        repository
            .findReviewById(reservationId)
            .orElseThrow(() -> new ApiException(404, "预约不存在"));
    if (targetStatus.equals(current.status())) {
      return ReviewOutcome.SUCCESS;
    }
    if ("PENDING".equals(current.status()) && !current.slotStart().isAfter(now)) {
      return ReviewOutcome.EXPIRED_CONFLICT;
    }
    return ReviewOutcome.STATUS_CONFLICT;
  }
}
