package com.clashcube.api.admin.controller;

import com.clashcube.api.admin.dto.AdminDtos.PagedResponse;
import com.clashcube.api.admin.security.AdminPermissionMatrix;
import com.clashcube.api.admin.security.AdminPrincipal;
import com.clashcube.api.admin.util.AdminDataMasking;
import java.sql.Timestamp;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/api/users")
public class AdminUsersController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;

  public AdminUsersController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
  }

  public record UserRow(long id, String email, Instant createdAt, Instant updatedAt) {}

  public record UserDetail(
      UserRow user,
      long orderCount,
      long paidOrderCount,
      Long totalPaidCents,
      Long paymentCount,
      Long paidPaymentCount,
      Instant lastOrderAt,
      Instant lastPaymentAt,
      boolean userPiiVisible
  ) {}

  private static Instant ts(Timestamp t) {
    return t == null ? null : t.toInstant();
  }

  @GetMapping
  public ResponseEntity<?> list(
      @AuthenticationPrincipal AdminPrincipal principal,
      @RequestParam(value = "email", required = false) String email,
      @RequestParam(value = "page", defaultValue = "0") int page,
      @RequestParam(value = "size", defaultValue = "20") int size
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.USER_READ)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }

    if (size < 1) size = 20;
    if (size > 100) size = 100;
    if (page < 0) page = 0;
    int offset = page * size;

    StringBuilder where = new StringBuilder(" WHERE 1=1 ");
    List<Object> args = new ArrayList<>();
    if (email != null && !email.isBlank()) {
      where.append(" AND u.email LIKE ? ");
      args.add("%" + email.trim().toLowerCase() + "%");
    }

    Long total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users u" + where, Long.class, args.toArray());

    boolean pii = principal.hasPermission(AdminPermissionMatrix.USER_PII_READ);
    List<UserRow> rows = jdbcTemplate.query(
        "SELECT u.id,u.email,u.created_at,u.updated_at FROM users u" + where + " ORDER BY u.id DESC LIMIT ? OFFSET ?",
        (rs, n) -> new UserRow(
            rs.getLong("id"),
            rs.getString("email"),
            ts(rs.getTimestamp("created_at")),
            ts(rs.getTimestamp("updated_at"))
        ),
        concat(args, size, offset)
    );
    List<UserRow> out = rows.stream().map(u -> redactUserRow(u, pii)).collect(Collectors.toList());

    return ResponseEntity.ok(new PagedResponse<>(out, total == null ? 0 : total, page, size));
  }

  @GetMapping("/{userId}")
  public ResponseEntity<?> detail(@AuthenticationPrincipal AdminPrincipal principal, @PathVariable("userId") long userId) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.USER_READ)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }
    try {
      boolean pii = principal.hasPermission(AdminPermissionMatrix.USER_PII_READ);
      UserRow user = jdbcTemplate.queryForObject(
          "SELECT id,email,created_at,updated_at FROM users WHERE id=?",
          (rs, n) -> new UserRow(
              rs.getLong("id"),
              rs.getString("email"),
              ts(rs.getTimestamp("created_at")),
              ts(rs.getTimestamp("updated_at"))
          ),
          userId
      );
      user = redactUserRow(user, pii);

      Long orderCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id = ?", Long.class, userId);
      Long paidCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id = ? AND status='PAID'", Long.class, userId);
      Long paidCentsOrders = jdbcTemplate.queryForObject(
          "SELECT COALESCE(SUM(amount_cents),0) FROM orders WHERE user_id = ? AND status='PAID'", Long.class, userId);

      Long paymentCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM payments WHERE user_id = ?", Long.class, userId);
      Long paidPaymentCount = jdbcTemplate.queryForObject(
          "SELECT COUNT(*) FROM payments WHERE user_id = ? AND status='PAID'", Long.class, userId);

      Timestamp lastOrderTs = jdbcTemplate.query(
          "SELECT MAX(created_at) FROM orders WHERE user_id = ?",
          rs -> {
            if (!rs.next()) {
              return null;
            }
            return rs.getTimestamp(1);
          },
          userId
      );
      Timestamp lastPaymentTs = jdbcTemplate.query(
          "SELECT MAX(updated_at) FROM payments WHERE user_id = ? AND status='PAID'",
          rs -> {
            if (!rs.next()) {
              return null;
            }
            return rs.getTimestamp(1);
          },
          userId
      );

      Instant lastOrderAt = lastOrderTs == null ? null : lastOrderTs.toInstant();
      Instant lastPaymentAt = lastPaymentTs == null ? null : lastPaymentTs.toInstant();

      if (!pii) {
        return ResponseEntity.ok(new UserDetail(
            user,
            orderCount == null ? 0 : orderCount,
            paidCount == null ? 0 : paidCount,
            null,
            null,
            null,
            lastOrderAt,
            null,
            false
        ));
      }
      return ResponseEntity.ok(new UserDetail(
          user,
          orderCount == null ? 0 : orderCount,
          paidCount == null ? 0 : paidCount,
          paidCentsOrders == null ? 0L : paidCentsOrders,
          paymentCount == null ? 0L : paymentCount,
          paidPaymentCount == null ? 0L : paidPaymentCount,
          lastOrderAt,
          lastPaymentAt,
          true
      ));
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "USER_NOT_FOUND"));
    }
  }

  private static UserRow redactUserRow(UserRow u, boolean userPiiVisible) {
    if (userPiiVisible) {
      return u;
    }
    return new UserRow(u.id(), AdminDataMasking.maskEmail(u.email()), u.createdAt(), u.updatedAt());
  }

  private static Object[] concat(List<Object> args, Object... tail) {
    Object[] out = new Object[args.size() + tail.length];
    for (int i = 0; i < args.size(); i++) out[i] = args.get(i);
    System.arraycopy(tail, 0, out, args.size(), tail.length);
    return out;
  }
}

