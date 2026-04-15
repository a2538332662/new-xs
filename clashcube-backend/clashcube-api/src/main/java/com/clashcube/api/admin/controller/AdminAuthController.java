package com.clashcube.api.admin.controller;

import com.clashcube.api.admin.security.AdminJwtService;
import com.clashcube.api.admin.security.AdminPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/api/auth")
public class AdminAuthController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;
  private final PasswordEncoder passwordEncoder;
  private final AdminJwtService adminJwtService;
  private final String bootstrapToken;

  public AdminAuthController(
      ObjectProvider<JdbcTemplate> jdbcTemplateProvider,
      PasswordEncoder passwordEncoder,
      AdminJwtService adminJwtService,
      @Value("${app.admin.bootstrap-token:}") String bootstrapToken
  ) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
    this.passwordEncoder = passwordEncoder;
    this.adminJwtService = adminJwtService;
    this.bootstrapToken = bootstrapToken;
  }

  public record AdminAuthResponse(long id, String email, String token) {}

  public record BootstrapRequest(@Email @NotBlank String email, @NotBlank String password) {}

  public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}
  public record MeResponse(long id, String email, String status, java.util.List<String> roleCodes, java.util.List<String> permissions) {}

  @PostMapping("/bootstrap")
  public ResponseEntity<?> bootstrap(
      @RequestHeader(value = "X-Admin-Bootstrap-Token", required = false) String token,
      @Valid @RequestBody BootstrapRequest req
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    }

    if (bootstrapToken == null || bootstrapToken.isBlank()) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "ADMIN_BOOTSTRAP_NOT_CONFIGURED"));
    }
    if (token == null || !bootstrapToken.equals(token)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "INVALID_BOOTSTRAP_TOKEN"));
    }

    Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM admin_users", Integer.class);
    if (count != null && count > 0) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "ADMIN_ALREADY_BOOTSTRAPPED"));
    }

    String email = req.email().trim().toLowerCase(Locale.ROOT);
    String hash = passwordEncoder.encode(req.password());

    SimpleJdbcInsert insert = new SimpleJdbcInsert(jdbcTemplate)
        .withTableName("admin_users")
        .usingColumns("email", "password_hash", "status")
        .usingGeneratedKeyColumns("id");

    long adminId;
    try {
      Number id = insert.executeAndReturnKey(Map.of(
          "email", email,
          "password_hash", hash,
          "status", "ACTIVE"
      ));
      adminId = id.longValue();
    } catch (DuplicateKeyException e) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "EMAIL_EXISTS"));
    }

    Long roleId = jdbcTemplate.queryForObject(
        "SELECT id FROM admin_roles WHERE code = 'ADMIN' LIMIT 1",
        Long.class
    );
    if (roleId != null) {
      jdbcTemplate.update(
          "INSERT INTO admin_user_roles (admin_user_id, role_id) VALUES (?, ?)",
          adminId,
          roleId
      );
    }

    String jwt = adminJwtService.createToken(adminId, email);
    return ResponseEntity.ok(new AdminAuthResponse(adminId, email, jwt));
  }

  @PostMapping("/login")
  public ResponseEntity<?> login(@Valid @RequestBody LoginRequest req) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    }

    String email = req.email().trim().toLowerCase(Locale.ROOT);
    AdminRow row;
    try {
      row = jdbcTemplate.queryForObject(
          "SELECT id, email, password_hash, status FROM admin_users WHERE email = ?",
          (rs, n) -> new AdminRow(
              rs.getLong("id"),
              rs.getString("email"),
              rs.getString("password_hash"),
              rs.getString("status")
          ),
          email
      );
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "INVALID_CREDENTIALS"));
    }

    if (!"ACTIVE".equals(row.status())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "ADMIN_DISABLED"));
    }
    if (!passwordEncoder.matches(req.password(), row.passwordHash())) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "INVALID_CREDENTIALS"));
    }

    jdbcTemplate.update("UPDATE admin_users SET last_login_at = ? WHERE id = ?", Instant.now(), row.id());
    String jwt = adminJwtService.createToken(row.id(), row.email());
    return ResponseEntity.ok(new AdminAuthResponse(row.id(), row.email(), jwt));
  }

  @GetMapping("/me")
  public ResponseEntity<?> me(@AuthenticationPrincipal AdminPrincipal principal) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    }
    if (principal == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "UNAUTHORIZED"));
    }
    String status = jdbcTemplate.queryForObject("SELECT status FROM admin_users WHERE id = ?", String.class, principal.adminUserId());
    return ResponseEntity.ok(new MeResponse(
        principal.adminUserId(),
        principal.email(),
        status == null ? "UNKNOWN" : status,
        principal.roleCodes(),
        principal.permissions()
    ));
  }

  private record AdminRow(long id, String email, String passwordHash, String status) {}
}

