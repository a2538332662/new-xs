package com.clashcube.api.controller;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;

  public HealthController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
  }

  @GetMapping("/api/health")
  public Map<String, Object> health() {
    Map<String, Object> out = new HashMap<>();
    out.put("status", "ok");
    out.put("time", Instant.now().toString());
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      out.put("db", "nodb");
      return out;
    }
    try {
      Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
      out.put("db", one != null && one == 1 ? "ok" : "unknown");
    } catch (Exception e) {
      out.put("db", "down");
    }
    return out;
  }
}

