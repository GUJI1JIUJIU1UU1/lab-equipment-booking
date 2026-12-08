package com.lab.share.auth.reservation;

import com.lab.share.auth.exception.ApiException;
import com.lab.share.auth.reservation.ReservationRepository.CancellationRow;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationCancellationTransactionService {
  public enum CancellationOutcome {
    SUCCESS,
    EXPIRED_CONFLICT,
    STARTED_CONFLICT,
    STATUS_CONFLICT
  }

  private final ReservationRepository repository;
  private final Clock clock;

  public ReservationCancellationTransactionService(ReservationRepository repository, Clock clock) {
    this.repository = repository;
    this.clock = clock;
  }

  @Transactional
  public CancellationOutcome cancel(long userId, long reservationId, long equipmentId) {
    repository.lockEquipment(equipmentId);
    CancellationRow row =
        repository
            .lockCancellationById(reservationId)
            .orElseThrow(() -> new ApiException(404, "预约不存在"));

    Instant now = clock.instant();
    if (row.userId() != userId) {
      throw new ApiException(404, "预约不存在");
    }
    if ("CANCELLED".equals(row.status())) {
      return CancellationOutcome.SUCCESS;
    }
    if (!"PENDING".equals(row.status()) && !"APPROVED".equals(row.status())) {
      return CancellationOutcome.STATUS_CONFLICT;
    }

    if (row.slotStart().isAfter(now)) {
      int updated = repository.cancel(reservationId, row.status(), now);
      return updated == 1
          ? CancellationOutcome.SUCCESS
          : outcomeAfterConcurrentUpdate(reservationId, now);
    }
    if ("APPROVED".equals(row.status())) {
      return CancellationOutcome.STARTED_CONFLICT;
    }

    int updated = repository.expirePending(reservationId, now);
    return updated == 1
        ? CancellationOutcome.EXPIRED_CONFLICT
        : outcomeAfterConcurrentUpdate(reservationId, now);
  }

  private CancellationOutcome outcomeAfterConcurrentUpdate(long reservationId, Instant now) {
    CancellationRow current =
        repository
            .findCancellationById(reservationId)
            .orElseThrow(() -> new ApiException(404, "预约不存在"));
    if ("CANCELLED".equals(current.status())) {
      return CancellationOutcome.SUCCESS;
    }
    if ("PENDING".equals(current.status()) && !current.slotStart().isAfter(now)) {
      return CancellationOutcome.EXPIRED_CONFLICT;
    }
    if ("APPROVED".equals(current.status()) && !current.slotStart().isAfter(now)) {
      return CancellationOutcome.STARTED_CONFLICT;
    }
    return CancellationOutcome.STATUS_CONFLICT;
  }
}
