package com.lab.share.auth.reservation;

import com.lab.share.auth.exception.ApiException;
import com.lab.share.auth.reservation.ReservationCancellationTransactionService.CancellationOutcome;
import com.lab.share.auth.reservation.ReservationDtos.CreateInput;
import com.lab.share.auth.reservation.ReservationDtos.Reservation;
import com.lab.share.auth.reservation.ReservationDtos.ReviewInput;
import com.lab.share.auth.reservation.ReservationRepository.CancellationRow;
import com.lab.share.auth.reservation.ReservationRepository.EquipmentRow;
import com.lab.share.auth.reservation.ReservationRepository.ReservationRow;
import com.lab.share.auth.reservation.ReservationReviewTransactionService.ReviewOutcome;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationService {
  private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");
  private static final Set<String> STATUSES =
      Set.of("PENDING", "APPROVED", "REJECTED", "CANCELLED", "EXPIRED");
  private final ReservationRepository repository;
  private final Clock clock;
  private final ReservationExpirationService expirationService;
  private final ReservationCancellationTransactionService cancellationTransactions;
  private final ReservationReviewTransactionService reviewTransactions;

  public ReservationService(
      ReservationRepository repository,
      Clock clock,
      ReservationExpirationService expirationService,
      ReservationCancellationTransactionService cancellationTransactions,
      ReservationReviewTransactionService reviewTransactions) {
    this.repository = repository;
    this.clock = clock;
    this.expirationService = expirationService;
    this.cancellationTransactions = cancellationTransactions;
    this.reviewTransactions = reviewTransactions;
  }

  @Transactional
  public Reservation create(long userId, CreateInput input) {
    String purpose = input.purpose().trim();
    if (purpose.isEmpty()) {
      throw new ApiException(400, "预约用途不能为空");
    }
    if (purpose.codePointCount(0, purpose.length()) > 200) {
      throw new ApiException(400, "预约用途不能超过200个字符");
    }

    Optional<EquipmentRow> equipment = repository.lockEquipment(input.equipmentId());
    if (equipment.isEmpty()) {
      throw new ApiException(404, "设备不存在");
    }
    if (!equipment.get().status().equals("AVAILABLE")) {
      throw new ApiException(409, "设备维护中不能预约", "EQUIPMENT_UNAVAILABLE");
    }

    boolean occupied = repository.lockActiveSlot(input.equipmentId(), input.slotStart());
    Instant now = clock.instant();
    validateSlot(input.slotStart(), now);

    if (occupied) {
      throw new ApiException(409, "该时段已被占用", "SLOT_CONFLICT");
    }

    Instant slotEnd = input.slotStart().plusSeconds(1800);
    try {
      long reservationId =
          repository.insert(
              userId,
              input.equipmentId(),
              input.slotStart(),
              slotEnd,
              purpose);
      return repository
          .findById(reservationId)
          .map(row -> toReservation(row, clock.instant()))
          .orElseThrow(() -> new ApiException(500, "预约创建成功但无法读取预约详情"));
    } catch (DuplicateKeyException exception) {
      if (isActiveSlotConflict(exception)) {
        throw new ApiException(409, "该时段已被占用", "SLOT_CONFLICT");
      }
      throw exception;
    }
  }

  public Reservation cancel(long userId, long reservationId) {
    CancellationOutcome outcome = cancelWithRetry(userId, reservationId);
    if (outcome == CancellationOutcome.EXPIRED_CONFLICT) {
      throw new ApiException(409, "预约已过期，不能取消");
    }
    if (outcome == CancellationOutcome.STARTED_CONFLICT) {
      throw new ApiException(409, "预约时段已开始，不能取消", "STARTED_CONFLICT");
    }
    if (outcome == CancellationOutcome.STATUS_CONFLICT) {
      throw new ApiException(409, "当前预约状态不能取消");
    }
    return repository
        .findById(reservationId)
        .map(row -> toReservation(row, clock.instant()))
        .orElseThrow(() -> new ApiException(404, "预约不存在"));
  }

  public Reservation review(long reviewerId, long reservationId, ReviewInput input) {
    String action = input == null ? null : input.action();
    if (!"APPROVE".equals(action) && !"REJECT".equals(action)) {
      throw new ApiException(400, "审批动作不合法");
    }
    String reason = "REJECT".equals(action) ? validatedReason(input.reason()) : null;
    ReservationRow row =
        repository.findById(reservationId).orElseThrow(() -> new ApiException(404, "预约不存在"));

    ReviewOutcome outcome =
        reviewWithRetry(reviewerId, reservationId, row.equipmentId(), action, reason);
    if (outcome == ReviewOutcome.EXPIRED_CONFLICT) {
      throw new ApiException(409, "预约已过期，不能审批", "STATUS_CONFLICT");
    }
    if (outcome == ReviewOutcome.EQUIPMENT_UNAVAILABLE) {
      throw new ApiException(409, "设备维护中不能批准", "EQUIPMENT_UNAVAILABLE");
    }
    if (outcome == ReviewOutcome.STATUS_CONFLICT) {
      throw new ApiException(409, "当前预约状态不能审批", "STATUS_CONFLICT");
    }
    return repository
        .findById(reservationId)
        .map(found -> toReservation(found, clock.instant()))
        .orElseThrow(() -> new ApiException(404, "预约不存在"));
  }

  public List<Reservation> findPending() {
    expirationService.expireScheduledBatch();
    Instant now = clock.instant();
    return repository.findPending(now).stream().map(row -> toReservation(row, now)).toList();
  }

  public List<Reservation> findForAdmin(String status) {
    String normalized = normalizeStatus(status);
    expirationService.expireScheduledBatch();
    Instant now = clock.instant();
    return repository.findAll(normalized).stream()
        .map(row -> toReservation(row, now))
        .toList();
  }

  private String normalizeStatus(String status) {
    if (status == null || status.isEmpty()) {
      return null;
    }
    if (!STATUSES.contains(status)) {
      throw new ApiException(400, "预约状态不合法");
    }
    return status;
  }

  private String validatedReason(String raw) {
    if (raw == null) {
      throw new ApiException(400, "驳回原因不能为空");
    }
    if (raw.codePointCount(0, raw.length()) > 200) {
      throw new ApiException(400, "驳回原因不能超过200个字符");
    }
    String stripped = raw.strip();
    if (stripped.isEmpty()) {
      throw new ApiException(400, "驳回原因不能为空");
    }
    return stripped;
  }

  private ReviewOutcome reviewWithRetry(
      long reviewerId, long reservationId, long equipmentId, String action, String reason) {
    for (int attempt = 1; ; attempt++) {
      try {
        return reviewTransactions.review(
            reviewerId, reservationId, equipmentId, action, reason);
      } catch (DataAccessException exception) {
        if (attempt == 2 || !isDeadlock(exception)) {
          throw exception;
        }
      }
    }
  }

  private CancellationOutcome cancelWithRetry(long userId, long reservationId) {
    for (int attempt = 1; ; attempt++) {
      CancellationRow row =
          repository
              .findCancellationById(reservationId)
              .orElseThrow(() -> new ApiException(404, "预约不存在"));
      try {
        return cancellationTransactions.cancel(userId, reservationId, row.equipmentId());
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

  public List<Reservation> findMine(long userId) {
    expirationService.expireMine(userId);
    Instant now = clock.instant();
    return repository.findAllByUserId(userId).stream()
        .map(row -> toReservation(row, now))
        .toList();
  }

  public Reservation findById(long userId, boolean administrator, long reservationId) {
    ReservationRow row =
        repository
            .findById(reservationId)
            .orElseThrow(() -> new ApiException(404, "预约不存在"));
    if (!administrator && row.userId() != userId) {
      throw new ApiException(404, "预约不存在");
    }
    if ("PENDING".equals(row.status())) {
      expirationService.expireReservation(row.reservationId(), row.equipmentId());
      row =
          repository
              .findById(reservationId)
              .orElseThrow(() -> new ApiException(404, "预约不存在"));
    }
    return toReservation(row, clock.instant());
  }

  private Reservation toReservation(ReservationRow row, Instant now) {
    String status =
        "PENDING".equals(row.status()) && !row.slotStart().isAfter(now)
            ? "EXPIRED"
            : row.status();
    String reviewReason = "REJECTED".equals(status) ? row.reviewReason() : null;
    return new Reservation(
        row.reservationId(),
        row.equipmentName(),
        row.applicantName(),
        row.slotStart(),
        row.slotEnd(),
        row.purpose(),
        status,
        reviewReason);
  }

  private void validateSlot(Instant slotStart, Instant now) {
    ZonedDateTime shanghai = slotStart.atZone(SHANGHAI);
    if (shanghai.getSecond() != 0
        || shanghai.getNano() != 0
        || (shanghai.getMinute() != 0 && shanghai.getMinute() != 30)) {
      throw new ApiException(400, "预约开始时间必须为上海整点或半点");
    }
    LocalTime shanghaiTime = shanghai.toLocalTime();
    if (shanghaiTime.isBefore(LocalTime.of(8, 0))
        || !shanghaiTime.isBefore(LocalTime.of(20, 0))) {
      throw new ApiException(400, "预约开始时间必须在上海时间08:00～20:00之间");
    }
    if (!slotStart.isAfter(now)) {
      throw new ApiException(400, "预约时段已开始或已过去");
    }
    LocalDate today = now.atZone(SHANGHAI).toLocalDate();
    LocalDate slotDate = shanghai.toLocalDate();
    if (slotDate.isBefore(today) || slotDate.isAfter(today.plusDays(6))) {
      throw new ApiException(400, "预约日期必须为上海当天至第6天");
    }
  }

  private boolean isActiveSlotConflict(DuplicateKeyException exception) {
    Throwable cause = exception.getMostSpecificCause();
    String message =
        (cause == null ? exception.getMessage() : cause.getMessage()).toLowerCase(Locale.ROOT);
    return message != null
        && (message.contains("uk_reservation_active_slot")
            || message.contains("active_slot"));
  }
}
