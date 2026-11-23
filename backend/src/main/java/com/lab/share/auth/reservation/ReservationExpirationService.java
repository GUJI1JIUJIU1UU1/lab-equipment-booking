package com.lab.share.auth.reservation;

import com.lab.share.auth.reservation.ReservationRepository.ExpirationCandidate;
import java.sql.SQLException;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.stereotype.Service;

@Service
public class ReservationExpirationService {
  private static final int BATCH_SIZE = 100;
  private final ReservationRepository repository;
  private final Clock clock;
  private final ReservationExpirationTransactionService transactions;

  public ReservationExpirationService(
      ReservationRepository repository,
      Clock clock,
      ReservationExpirationTransactionService transactions) {
    this.repository = repository;
    this.clock = clock;
    this.transactions = transactions;
  }

  public int expireMine(long userId) {
    return executeWithRetry(
        repository.findDuePendingByUserId(userId, clock.instant(), BATCH_SIZE));
  }

  public int expireReservation(long reservationId, long equipmentId) {
    return executeWithRetry(List.of(new ExpirationCandidate(reservationId, equipmentId)));
  }

  public int expireScheduledBatch() {
    return executeWithRetry(repository.findDuePending(clock.instant(), BATCH_SIZE));
  }

  private int executeWithRetry(List<ExpirationCandidate> candidates) {
    if (candidates.isEmpty()) {
      return 0;
    }
    for (int attempt = 1; ; attempt++) {
      try {
        return transactions.expireBatch(candidates);
      } catch (DataAccessException exception) {
        if (attempt == 2 || !isDeadlock(exception)) {
          throw exception;
        }
      }
    }
  }

  private boolean isDeadlock(Throwable throwable) {
    Throwable current = throwable;
    while (current != null) {
      if (current instanceof DeadlockLoserDataAccessException) {
        return true;
      }
      if (current instanceof SQLException sqlException
          && ("40001".equals(sqlException.getSQLState()) || sqlException.getErrorCode() == 1213)) {
        return true;
      }
      String message = current.getMessage();
      if (message != null && message.toLowerCase(Locale.ROOT).contains("deadlock")) {
        return true;
      }
      if (current.getCause() == current) {
        break;
      }
      current = current.getCause();
    }
    return false;
  }
}
