package com.lab.share.auth.usage;

import com.lab.share.auth.exception.ApiException;
import com.lab.share.auth.usage.UsageDtos.Detail;
import java.time.Clock;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsageService {
  private final UsageRepository repository;
  private final Clock clock;
  public UsageService(UsageRepository repository, Clock clock) {
    this.repository = repository; this.clock = clock;
  }
  private void owner(UsageRepository.Booking booking, long userId) {
    if (booking.userId() != userId) throw new ApiException(404, "预约或使用记录不存在");
  }
  @Transactional(readOnly = true)
  public Detail find(long userId, long reservationId) {
    owner(repository.booking(reservationId, false), userId);
    return repository.detail(reservationId, false);
  }
  @Transactional
  public Detail start(long userId, long reservationId) {
    var hint = repository.booking(reservationId, false);
    owner(hint, userId);
    String equipmentStatus = repository.lockEquipment(hint.equipmentId());
    var booking = repository.booking(reservationId, true);
    owner(booking, userId);
    var existing = repository.detail(reservationId, true);
    if (existing != null) return existing;
    var now = clock.instant();
    if ("MAINTENANCE".equals(equipmentStatus))
      throw new ApiException(409, "设备维护中，无法开始使用", "EQUIPMENT_UNAVAILABLE");
    if (!"APPROVED".equals(booking.status())
        || now.isBefore(booking.start()) || !now.isBefore(booking.end()))
      throw new ApiException(409, "当前预约状态、设备状态或服务器时间不允许此操作");
    repository.insert(reservationId, now.truncatedTo(ChronoUnit.MICROS));
    return repository.detail(reservationId, true);
  }
  @Transactional
  public Detail finish(long userId, long usageId, String notes) {
    long reservationId = repository.reservationForUsage(usageId);
    var hint = repository.booking(reservationId, false);
    owner(hint, userId);
    repository.lockEquipment(hint.equipmentId());
    owner(repository.booking(reservationId, true), userId);
    var existing = repository.detail(reservationId, true);
    if (existing == null || existing.usageId() != usageId) throw new ApiException(404, "预约或使用记录不存在");
    if ("COMPLETED".equals(existing.status())) return existing;
    var end = clock.instant().truncatedTo(ChronoUnit.MICROS);
    if (end.isBefore(existing.actualStart())) throw new ApiException(409, "当前预约状态、设备状态或服务器时间不允许此操作");
    repository.finish(usageId, end, Duration.between(existing.actualStart(), end).getSeconds(), notes);
    return repository.detail(reservationId, true);
  }
}
