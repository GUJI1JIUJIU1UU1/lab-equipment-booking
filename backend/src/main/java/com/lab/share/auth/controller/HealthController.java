package com.lab.share.auth.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
public class HealthController {
  @GetMapping("/lab/health")
  public Map<String, String> health() {
    return Map.of("status", "UP");
  }
}
