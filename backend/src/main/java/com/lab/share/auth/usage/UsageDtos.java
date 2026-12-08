package com.lab.share.auth.usage;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

public final class UsageDtos {
  private UsageDtos() {}

  @JsonInclude(JsonInclude.Include.ALWAYS)
  public record Detail(long usageId, long reservationId, Instant actualStart,
      Instant actualEnd, Long durationSeconds, String status, String notes) {}

  // D alone preserves data:null under the shared non_null serialization policy.
  @JsonInclude(JsonInclude.Include.ALWAYS)
  public record Response(int code, String msg, Detail data) {
    public static Response ok(Detail data) { return new Response(200, "操作成功", data); }
  }
}
