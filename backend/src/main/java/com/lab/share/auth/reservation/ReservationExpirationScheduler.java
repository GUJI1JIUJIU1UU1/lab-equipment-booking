package com.lab.share.auth.reservation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReservationExpirationScheduler {
  private static final Logger LOG = LoggerFactory.getLogger(ReservationExpirationScheduler.class);
  private final ReservationExpirationService expirationService;

  public ReservationExpirationScheduler(ReservationExpirationService expirationService) {
    this.expirationService = expirationService;
  }

  @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
  public void expireDueReservations() {
    try {
      expirationService.expireScheduledBatch();
    } catch (DataAccessException exception) {
      LOG.warn("预约过期批次处理失败，将在下一轮继续: {}", exception.getClass().getSimpleName());
    }
  }
}
