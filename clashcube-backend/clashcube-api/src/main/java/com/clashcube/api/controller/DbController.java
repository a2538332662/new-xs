package com.clashcube.api.controller;

import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DbController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;

  public DbController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
  }

  @GetMapping("/api/db/ping")
  public ResponseEntity<Map<String, Object>> ping() {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "status", "disabled",
          "reason", "no JdbcTemplate (DB not configured / nodb profile)",
          "time", Instant.now().toString()
      ));
    }

    Integer one = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
    return ResponseEntity.ok(Map.of(
        "status", "ok",
        "result", one,
        "time", Instant.now().toString()
    ));
  }
}

