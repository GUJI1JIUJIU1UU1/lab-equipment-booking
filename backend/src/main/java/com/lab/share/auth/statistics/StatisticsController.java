package com.lab.share.auth.statistics;

import com.lab.share.auth.dto.ApiResponse;
import com.lab.share.auth.statistics.StatisticsDtos.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/lab/usage/statistics")
@PreAuthorize("hasRole('ADMIN')")
public class StatisticsController {
  private final StatisticsService service;
  public StatisticsController(StatisticsService service) { this.service = service; }
  @GetMapping
  public ApiResponse<Summary> summary() {
    return ApiResponse.ok("查询整体使用统计成功", service.summary());
  }
  @GetMapping("/range")
  public ApiResponse<Range> range(@RequestParam String dateFrom, @RequestParam String dateTo) {
    return ApiResponse.ok("查询日期使用统计成功", service.range(dateFrom, dateTo));
  }
}

