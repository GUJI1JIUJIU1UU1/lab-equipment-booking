package com.lab.share.auth.statistics;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.lab.share.auth.exception.ApiException;
import com.lab.share.auth.statistics.StatisticsDtos.*;

@Service
@Transactional(readOnly = true)
public class StatisticsService {
  private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
  private final StatisticsRepository repository;
  public StatisticsService(StatisticsRepository repository) { this.repository = repository; }
  public Summary summary() { return repository.summary(); }
  public Range range(String dateFrom, String dateTo) {
    LocalDate start = date(dateFrom), end = date(dateTo);
    if (start.isAfter(end)) throw new ApiException(400, "开始日期不能晚于结束日期");
    if (ChronoUnit.DAYS.between(start, end) >= 31)
      throw new ApiException(400, "日期范围包含首尾，最多31天");
    var rows = repository.equipment(start.atStartOfDay(ZONE).toInstant(),
        end.plusDays(1).atStartOfDay(ZONE).toInstant());
    // Derive all views from a single query, so concurrent updates cannot split the totals.
    var summary = new Summary(rows.stream().mapToLong(Equipment::reservationCount).sum(),
        rows.stream().mapToLong(Equipment::approvedCount).sum(),
        rows.stream().mapToLong(Equipment::completedUsageCount).sum(),
        rows.stream().mapToLong(Equipment::totalUsageSeconds).sum());
    var ranking = rows.stream().sorted(Comparator.comparingLong(Equipment::totalUsageSeconds)
        .reversed().thenComparingLong(Equipment::equipmentId)).toList();
    return new Range(start, end, ZONE.getId(), summary, ranking, ranking);
  }
  private LocalDate date(String text) {
    try {
      if (text == null || !text.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}") || text.startsWith("0000"))
        throw new DateTimeParseException("Invalid date", text == null ? "" : text, 0);
      return LocalDate.parse(text);
    } catch (DateTimeParseException e) {
      throw new ApiException(400, "日期必须为有效的 YYYY-MM-DD");
    }
  }
}

