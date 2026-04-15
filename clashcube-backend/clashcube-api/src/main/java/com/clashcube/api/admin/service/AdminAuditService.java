package com.clashcube.api.admin.service;

import com.clashcube.api.admin.security.AdminPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Service;

@Service
public class AdminAuditService {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;

  public AdminAuditService(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
  }

  public void record(
      AdminPrincipal principal,
      HttpServletRequest request,
      String action,
      String targetType,
      String targetId,
      String diffJson
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return;

    String requestId = request.getHeader("X-Request-Id");
    String ip = request.getHeader("X-Forwarded-For");
    if (ip == null || ip.isBlank()) ip = request.getRemoteAddr();
    String ua = request.getHeader("User-Agent");

    SimpleJdbcInsert insert = new SimpleJdbcInsert(jdbcTemplate)
        .withTableName("admin_audit_log")
        .usingColumns("admin_user_id", "action", "target_type", "target_id", "request_id", "ip", "user_agent", "diff_json");

    Map<String, Object> row = new HashMap<>();
    row.put("admin_user_id", principal == null ? null : principal.adminUserId());
    row.put("action", action);
    row.put("target_type", targetType);
    row.put("target_id", targetId);
    row.put("request_id", requestId);
    row.put("ip", ip);
    row.put("user_agent", ua);
    row.put("diff_json", diffJson);
    insert.execute(row);
  }
}

