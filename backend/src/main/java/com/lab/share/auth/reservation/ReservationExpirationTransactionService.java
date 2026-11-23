package com.lab.share.auth.reservation;

import com.lab.share.auth.reservation.ReservationRepository.ExpirationCandidate;
import com.lab.share.auth.reservation.ReservationRepository.ExpirationRow;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationExpirationTransactionService {
  private final ReservationRepository repository;
  private final Clock clock;

  public ReservationExpirationTransactionService(ReservationRepository repository, Clock clock) {
    this.repository = repository;
    this.clock = clock;
  }

  @Transactional
  public int expireBatch(List<ExpirationCandidate> candidates) {
    List<ExpirationCandidate> ordered =
        candidates.stream()
            .sorted(
                Comparator.comparingLong(ExpirationCandidate::equipmentId)
                    .thenComparingLong(ExpirationCandidate::reservationId))
            .toList();

    ordered.stream()
        .map(ExpirationCandidate::equipmentId)
        .distinct()
        .sorted()
        .forEach(repository::lockEquipment);

    List<ExpirationRow> lockedRows = new ArrayList<>();
    for (ExpirationCandidate candidate : ordered) {
      repository.lockExpirationById(candidate.reservationId()).ifPresent(lockedRows::add);
    }

    Instant now = clock.instant();
    int expired = 0;
    for (ExpirationRow row : lockedRows) {
      if (!"PENDING".equals(row.status()) || row.slotStart().isAfter(now)) {
        continue;
      }
      int updated = repository.expirePending(row.reservationId(), now);
      if (updated == 1) {
        expired++;
      } else {
        // 条件更新未命中时重新读取最终状态，不覆盖其他事务的状态转换。
        repository.findExpirationById(row.reservationId());
      }
    }
    return expired;
  }
}
