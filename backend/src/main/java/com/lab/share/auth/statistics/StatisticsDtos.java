package com.lab.share.auth.statistics;

import java.time.LocalDate;
import java.util.List;

public final class StatisticsDtos {
  private StatisticsDtos() {}
  public record Summary(long reservationCount, long approvedCount, long completedUsageCount,
      long totalUsageSeconds) {}
  public record Equipment(long equipmentId, String equipmentName, long reservationCount,
      long approvedCount, long completedUsageCount, long totalUsageSeconds) {}
  public record Range(LocalDate dateFrom, LocalDate dateTo, String timeZone,
      Summary totals, List<Equipment> equipment, List<Equipment> ranking) {}
}

