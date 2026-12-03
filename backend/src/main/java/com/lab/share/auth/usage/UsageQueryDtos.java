package com.lab.share.auth.usage;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

public final class UsageQueryDtos {
  private UsageQueryDtos() {}
  @JsonInclude(JsonInclude.Include.ALWAYS)
  public record Row(long usageId, String equipmentName, String applicantName,
      Instant actualStart, Instant actualEnd, Long durationSeconds, String status) {}
  public record ListResponse(int code, String msg, List<Row> data) {}
  public record PageResponse(int code, String msg, List<Row> rows, long total) {}
  public record Filter(Long equipmentId, Long userId, String status, Instant from,
      Instant until, int pageNum, int pageSize) {}
}
