package com.clashcube.api.admin.controller;

import com.clashcube.api.admin.dto.AdminDtos.PagedResponse;
import com.clashcube.api.admin.security.AdminPermissionMatrix;
import com.clashcube.api.admin.security.AdminPrincipal;
import com.clashcube.api.admin.util.AdminDataMasking;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/api/audit-logs")
public class AdminAuditController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;

  public AdminAuditController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
  }

  public record AuditRow(
      long id,
      Long adminUserId,
      String action,
      String targetType,
      String targetId,
      String requestId,
      String ip,
      String userAgent,
      String diffJson,
      Instant createdAt
  ) {}

  private static Instant ts(Timestamp t) {
    return t == null ? null : t.toInstant();
  }

  @GetMapping
  public ResponseEntity<?> list(
      @AuthenticationPrincipal AdminPrincipal principal,
      @RequestParam(value = "action", required = false) String action,
      @RequestParam(value = "targetType", required = false) String targetType,
      @RequestParam(value = "targetId", required = false) String targetId,
      @RequestParam(value = "page", defaultValue = "0") int page,
      @RequestParam(value = "size", defaultValue = "20") int size
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.AUDIT_READ)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }

    if (size < 1) size = 20;
    if (size > 100) size = 100;
    if (page < 0) page = 0;
    int offset = page * size;

    StringBuilder where = new StringBuilder(" WHERE 1=1 ");
    List<Object> args = new ArrayList<>();
    if (action != null && !action.isBlank()) { where.append(" AND action = ? "); args.add(action.trim()); }
    if (targetType != null && !targetType.isBlank()) { where.append(" AND target_type = ? "); args.add(targetType.trim()); }
    if (targetId != null && !targetId.isBlank()) { where.append(" AND target_id = ? "); args.add(targetId.trim()); }

    Long total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM admin_audit_log" + where, Long.class, args.toArray());

    boolean sensitive = principal.hasPermission(AdminPermissionMatrix.AUDIT_SENSITIVE_READ);
    List<AuditRow> rows = jdbcTemplate.query(
        "SELECT id,admin_user_id,action,target_type,target_id,request_id,ip,user_agent,diff_json,created_at FROM admin_audit_log"
            + where + " ORDER BY id DESC LIMIT ? OFFSET ?",
        (rs, n) -> new AuditRow(
            rs.getLong("id"),
            rs.getObject("admin_user_id") == null ? null : rs.getLong("admin_user_id"),
            rs.getString("action"),
            rs.getString("target_type"),
            rs.getString("target_id"),
            rs.getString("request_id"),
            rs.getString("ip"),
            rs.getString("user_agent"),
            rs.getString("diff_json"),
            ts(rs.getTimestamp("created_at"))
        ),
        concat(args, size, offset)
    );

    List<AuditRow> out = sensitive
        ? rows
        : rows.stream().map(r -> new AuditRow(
            r.id(),
            r.adminUserId(),
            r.action(),
            r.targetType(),
            r.targetId(),
            r.requestId(),
            r.ip(),
            r.userAgent(),
            AdminDataMasking.redactAuditDiffJson(r.diffJson()),
            r.createdAt()
        )).collect(Collectors.toList());

    return ResponseEntity.ok(new PagedResponse<>(out, total == null ? 0 : total, page, size));
  }

  private static Object[] concat(List<Object> args, Object... tail) {
    Object[] out = new Object[args.size() + tail.length];
    for (int i = 0; i < args.size(); i++) out[i] = args.get(i);
    System.arraycopy(tail, 0, out, args.size(), tail.length);
    return out;
  }
}

