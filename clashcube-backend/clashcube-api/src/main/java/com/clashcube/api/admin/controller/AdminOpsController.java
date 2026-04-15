package com.clashcube.api.admin.controller;

import com.clashcube.api.admin.security.AdminPermissionMatrix;
import com.clashcube.api.admin.security.AdminPrincipal;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/api/ops")
public class AdminOpsController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;

  public AdminOpsController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
  }

  @GetMapping("/metrics")
  public ResponseEntity<?> metrics(@AuthenticationPrincipal AdminPrincipal principal) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.OPS_METRICS_READ)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }

    Long order24h = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE created_at >= NOW() - INTERVAL 1 DAY", Long.class);
    Long paid24h = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM payments WHERE status='PAID' AND updated_at >= NOW() - INTERVAL 1 DAY", Long.class);
    Long audit24h = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM admin_audit_log WHERE created_at >= NOW() - INTERVAL 1 DAY", Long.class);
    Long err24h = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM admin_audit_log WHERE action LIKE '%FAIL%' AND created_at >= NOW() - INTERVAL 1 DAY", Long.class);
    Long revenue24h = jdbcTemplate.queryForObject("SELECT COALESCE(SUM(amount_cents),0) FROM orders WHERE status='PAID' AND updated_at >= NOW() - INTERVAL 1 DAY", Long.class);

    return ResponseEntity.ok(Map.of(
        "orders24h", order24h == null ? 0 : order24h,
        "paidPayments24h", paid24h == null ? 0 : paid24h,
        "auditEvents24h", audit24h == null ? 0 : audit24h,
        "failureEvents24h", err24h == null ? 0 : err24h,
        "revenueCents24h", revenue24h == null ? 0 : revenue24h
    ));
  }
}
