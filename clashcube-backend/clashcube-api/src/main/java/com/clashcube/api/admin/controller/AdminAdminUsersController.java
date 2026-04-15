package com.clashcube.api.admin.controller;

import com.clashcube.api.admin.dto.AdminDtos.PagedResponse;
import com.clashcube.api.admin.security.AdminPermissionMatrix;
import com.clashcube.api.admin.security.AdminPrincipal;
import com.clashcube.api.admin.service.AdminAuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/api/admin-users")
public class AdminAdminUsersController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;
  private final PasswordEncoder passwordEncoder;
  private final AdminAuditService audit;

  public AdminAdminUsersController(
      ObjectProvider<JdbcTemplate> jdbcTemplateProvider,
      PasswordEncoder passwordEncoder,
      AdminAuditService audit
  ) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
    this.passwordEncoder = passwordEncoder;
    this.audit = audit;
  }

  public record AdminRoleRow(long id, String code, String name) {}

  public record AdminUserRow(
      long id,
      String email,
      String status,
      Instant lastLoginAt,
      Instant createdAt,
      Instant updatedAt,
      List<String> roleCodes
  ) {}

  public record AdminUserDetail(AdminUserRow user, List<AdminRoleRow> roles) {}

  public record CreateAdminUserRequest(@Email @NotBlank String email, @NotBlank String password, List<String> roleCodes) {}

  public record UpdateStatusRequest(@NotBlank String status) {}

  public record ResetPasswordRequest(@NotBlank String password) {}

  public record UpdateRolesRequest(List<String> roleCodes) {}

  private static Instant ts(Timestamp t) {
    return t == null ? null : t.toInstant();
  }

  private static Object[] concat(List<Object> args, Object... tail) {
    Object[] out = new Object[args.size() + tail.length];
    for (int i = 0; i < args.size(); i++) out[i] = args.get(i);
    System.arraycopy(tail, 0, out, args.size(), tail.length);
    return out;
  }

  private ResponseEntity<?> forbidden() {
    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
  }

  private boolean isSuper(AdminPrincipal principal) {
    return principal != null && principal.hasPermission(AdminPermissionMatrix.ADMIN_USER_MANAGE);
  }

  private List<String> normalizeRoleCodes(List<String> roleCodes) {
    if (roleCodes == null || roleCodes.isEmpty()) return List.of("OPS");
    return roleCodes.stream()
        .filter(v -> v != null && !v.isBlank())
        .map(v -> v.trim().toUpperCase(Locale.ROOT))
        .distinct()
        .toList();
  }

  @GetMapping("/roles")
  public ResponseEntity<?> roles(@AuthenticationPrincipal AdminPrincipal principal) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (!isSuper(principal)) return forbidden();
    List<AdminRoleRow> rows = jdbcTemplate.query(
        "SELECT id, code, name FROM admin_roles ORDER BY id ASC",
        (rs, n) -> new AdminRoleRow(rs.getLong("id"), rs.getString("code"), rs.getString("name"))
    );
    return ResponseEntity.ok(rows);
  }

  @GetMapping
  public ResponseEntity<?> list(
      @AuthenticationPrincipal AdminPrincipal principal,
      @RequestParam(value = "email", required = false) String email,
      @RequestParam(value = "status", required = false) String status,
      @RequestParam(value = "page", defaultValue = "0") int page,
      @RequestParam(value = "size", defaultValue = "20") int size
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (!isSuper(principal)) return forbidden();
    if (size < 1) size = 20;
    if (size > 100) size = 100;
    if (page < 0) page = 0;
    int offset = page * size;

    StringBuilder where = new StringBuilder(" WHERE 1=1 ");
    List<Object> args = new ArrayList<>();
    if (email != null && !email.isBlank()) {
      where.append(" AND au.email LIKE ? ");
      args.add("%" + email.trim().toLowerCase(Locale.ROOT) + "%");
    }
    if (status != null && !status.isBlank()) {
      where.append(" AND au.status = ? ");
      args.add(status.trim().toUpperCase(Locale.ROOT));
    }

    Long total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM admin_users au" + where, Long.class, args.toArray());
    List<AdminUserRow> rows = jdbcTemplate.query(
        "SELECT au.id, au.email, au.status, au.last_login_at, au.created_at, au.updated_at "
            + "FROM admin_users au " + where + " ORDER BY au.id DESC LIMIT ? OFFSET ?",
        (rs, n) -> {
          long userId = rs.getLong("id");
          List<String> roleCodes = jdbcTemplate.query(
              "SELECT r.code FROM admin_user_roles ur JOIN admin_roles r ON ur.role_id = r.id WHERE ur.admin_user_id = ? ORDER BY r.id",
              (rr, x) -> rr.getString("code"),
              userId
          );
          return new AdminUserRow(
              userId,
              rs.getString("email"),
              rs.getString("status"),
              ts(rs.getTimestamp("last_login_at")),
              ts(rs.getTimestamp("created_at")),
              ts(rs.getTimestamp("updated_at")),
              roleCodes
          );
        },
        concat(args, size, offset)
    );
    return ResponseEntity.ok(new PagedResponse<>(rows, total == null ? 0 : total, page, size));
  }

  @GetMapping("/{adminUserId}")
  public ResponseEntity<?> detail(
      @AuthenticationPrincipal AdminPrincipal principal,
      @PathVariable("adminUserId") long adminUserId
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (!isSuper(principal)) return forbidden();
    try {
      AdminUserRow row = jdbcTemplate.queryForObject(
          "SELECT au.id, au.email, au.status, au.last_login_at, au.created_at, au.updated_at FROM admin_users au WHERE au.id = ?",
          (rs, n) -> new AdminUserRow(
              rs.getLong("id"),
              rs.getString("email"),
              rs.getString("status"),
              ts(rs.getTimestamp("last_login_at")),
              ts(rs.getTimestamp("created_at")),
              ts(rs.getTimestamp("updated_at")),
              jdbcTemplate.query(
                  "SELECT r.code FROM admin_user_roles ur JOIN admin_roles r ON ur.role_id = r.id WHERE ur.admin_user_id = ? ORDER BY r.id",
                  (rr, x) -> rr.getString("code"),
                  adminUserId
              )
          ),
          adminUserId
      );
      List<AdminRoleRow> roles = jdbcTemplate.query(
          "SELECT r.id, r.code, r.name FROM admin_roles r "
              + "JOIN admin_user_roles ur ON ur.role_id = r.id "
              + "WHERE ur.admin_user_id = ? ORDER BY r.id",
          (rs, n) -> new AdminRoleRow(rs.getLong("id"), rs.getString("code"), rs.getString("name")),
          adminUserId
      );
      return ResponseEntity.ok(new AdminUserDetail(row, roles));
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "ADMIN_USER_NOT_FOUND"));
    }
  }

  @PostMapping
  public ResponseEntity<?> create(
      @AuthenticationPrincipal AdminPrincipal principal,
      HttpServletRequest request,
      @Valid @RequestBody CreateAdminUserRequest req
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (!isSuper(principal)) return forbidden();

    String email = req.email().trim().toLowerCase(Locale.ROOT);
    String hash = passwordEncoder.encode(req.password());
    List<String> roleCodes = normalizeRoleCodes(req.roleCodes());

    SimpleJdbcInsert insert = new SimpleJdbcInsert(jdbcTemplate)
        .withTableName("admin_users")
        .usingColumns("email", "password_hash", "status")
        .usingGeneratedKeyColumns("id");
    long adminUserId;
    try {
      Number id = insert.executeAndReturnKey(Map.of("email", email, "password_hash", hash, "status", "ACTIVE"));
      adminUserId = id.longValue();
    } catch (DuplicateKeyException e) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "EMAIL_EXISTS"));
    }

    applyRoles(jdbcTemplate, adminUserId, roleCodes);
    Map<String, Object> diff = new HashMap<>();
    diff.put("email", email);
    diff.put("roles", roleCodes);
    audit.record(principal, request, "ADMIN_USER_CREATE", "admin_user", Long.toString(adminUserId), diff.toString());
    return detail(principal, adminUserId);
  }

  @PatchMapping("/{adminUserId}/status")
  public ResponseEntity<?> updateStatus(
      @AuthenticationPrincipal AdminPrincipal principal,
      HttpServletRequest request,
      @PathVariable("adminUserId") long adminUserId,
      @Valid @RequestBody UpdateStatusRequest req
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (!isSuper(principal)) return forbidden();
    if (principal != null && principal.adminUserId() == adminUserId) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "CANNOT_DISABLE_SELF"));
    }

    String status = req.status().trim().toUpperCase(Locale.ROOT);
    if (!"ACTIVE".equals(status) && !"DISABLED".equals(status)) {
      return ResponseEntity.badRequest().body(Map.of("error", "INVALID_STATUS"));
    }
    int updated = jdbcTemplate.update("UPDATE admin_users SET status = ? WHERE id = ?", status, adminUserId);
    if (updated == 0) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "ADMIN_USER_NOT_FOUND"));
    audit.record(principal, request, "ADMIN_USER_STATUS_UPDATE", "admin_user", Long.toString(adminUserId), "{\"status\":\"" + status + "\"}");
    return detail(principal, adminUserId);
  }

  @PatchMapping("/{adminUserId}/password")
  public ResponseEntity<?> resetPassword(
      @AuthenticationPrincipal AdminPrincipal principal,
      HttpServletRequest request,
      @PathVariable("adminUserId") long adminUserId,
      @Valid @RequestBody ResetPasswordRequest req
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (!isSuper(principal)) return forbidden();
    int updated = jdbcTemplate.update("UPDATE admin_users SET password_hash = ? WHERE id = ?", passwordEncoder.encode(req.password()), adminUserId);
    if (updated == 0) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "ADMIN_USER_NOT_FOUND"));
    audit.record(principal, request, "ADMIN_USER_PASSWORD_RESET", "admin_user", Long.toString(adminUserId), "{\"reset\":true}");
    return ResponseEntity.ok(Map.of("ok", true));
  }

  @PatchMapping("/{adminUserId}/roles")
  public ResponseEntity<?> updateRoles(
      @AuthenticationPrincipal AdminPrincipal principal,
      HttpServletRequest request,
      @PathVariable("adminUserId") long adminUserId,
      @Valid @RequestBody UpdateRolesRequest req
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (!isSuper(principal)) return forbidden();
    List<String> roleCodes = normalizeRoleCodes(req.roleCodes());
    if (roleCodes.isEmpty()) {
      return ResponseEntity.badRequest().body(Map.of("error", "ROLE_REQUIRED"));
    }
    if (principal != null && principal.adminUserId() == adminUserId && roleCodes.stream().noneMatch("ADMIN"::equals)) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "CANNOT_REMOVE_SELF_ADMIN"));
    }
    Integer exists = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM admin_users WHERE id = ?", Integer.class, adminUserId);
    if (exists == null || exists == 0) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "ADMIN_USER_NOT_FOUND"));

    applyRoles(jdbcTemplate, adminUserId, roleCodes);
    audit.record(
        principal,
        request,
        "ADMIN_USER_ROLES_UPDATE",
        "admin_user",
        Long.toString(adminUserId),
        "{\"roles\":\"" + roleCodes.stream().collect(Collectors.joining(",")) + "\"}"
    );
    return detail(principal, adminUserId);
  }

  private void applyRoles(JdbcTemplate jdbcTemplate, long adminUserId, List<String> roleCodes) {
    List<String> codes = normalizeRoleCodes(roleCodes);
    List<Long> roleIds = new ArrayList<>();
    for (String code : codes) {
      List<Long> found = jdbcTemplate.query(
          "SELECT id FROM admin_roles WHERE code = ? LIMIT 1",
          (rs, n) -> rs.getLong("id"),
          code
      );
      if (!found.isEmpty()) roleIds.add(found.get(0));
    }
    if (roleIds.isEmpty()) {
      Long fallback = jdbcTemplate.queryForObject("SELECT id FROM admin_roles WHERE code = 'OPS' LIMIT 1", Long.class);
      if (fallback != null) roleIds.add(fallback);
    }
    jdbcTemplate.update("DELETE FROM admin_user_roles WHERE admin_user_id = ?", adminUserId);
    for (Long roleId : roleIds) {
      jdbcTemplate.update("INSERT INTO admin_user_roles (admin_user_id, role_id) VALUES (?, ?)", adminUserId, roleId);
    }
  }
}
