package com.clashcube.api.auth;

import com.clashcube.api.auth.AuthDtos.AuthResponse;
import com.clashcube.api.auth.AuthDtos.LoginRequest;
import com.clashcube.api.auth.AuthDtos.RegisterRequest;
import com.clashcube.api.security.JwtService;
import com.clashcube.api.security.UserPrincipal;
import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;
  private final PasswordHasher passwordHasher;
  private final JwtService jwtService;

  public AuthController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider, PasswordHasher passwordHasher, JwtService jwtService) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
    this.passwordHasher = passwordHasher;
    this.jwtService = jwtService;
  }

  @PostMapping("/register")
  public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest req) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "error", "DB_NOT_CONFIGURED"
      ));
    }

    String email = req.email().trim().toLowerCase(Locale.ROOT);
    String hash = passwordHasher.hash(req.password());

    SimpleJdbcInsert insert = new SimpleJdbcInsert(jdbcTemplate)
        .withTableName("users")
        .usingColumns("email", "password_hash")
        .usingGeneratedKeyColumns("id");

    try {
      Number id = insert.executeAndReturnKey(Map.of(
          "email", email,
          "password_hash", hash
      ));
      String token = jwtService.createToken(id.longValue(), email);
      return ResponseEntity.ok(new AuthResponse(id.longValue(), email, token));
    } catch (DuplicateKeyException e) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
          "error", "EMAIL_EXISTS"
      ));
    }
  }

  @PostMapping("/login")
  public ResponseEntity<?> login(@RequestBody LoginPayload payload) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "error", "DB_NOT_CONFIGURED"
      ));
    }

    String openId = payload.getOpenId() == null ? "" : payload.getOpenId().trim();
    if (!openId.isEmpty()) {
      return miniappLogin(jdbcTemplate, openId, payload.getNickname(), payload.getAvatarUrl());
    }

    if (payload.getEmail() == null || payload.getPassword() == null
        || payload.getEmail().isBlank() || payload.getPassword().isEmpty()) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
          "error", "INVALID_REQUEST",
          "message", "需要 openId，或 email+password"
      ));
    }

    LoginRequest req = new LoginRequest(payload.getEmail(), payload.getPassword());
    return emailPasswordLogin(jdbcTemplate, req);
  }

  private ResponseEntity<?> miniappLogin(
      JdbcTemplate jdbc,
      String openId,
      String nickname,
      String avatarUrl
  ) {
    try {
      UserMiniRow row = jdbc.queryForObject(
          "SELECT id, openid, nickname, avatar_url FROM users WHERE openid = ?",
          (rs, n) -> new UserMiniRow(
              rs.getLong("id"),
              rs.getString("openid"),
              rs.getString("nickname"),
              rs.getString("avatar_url")
          ),
          openId
      );
      if (nickname != null && !nickname.isBlank()) {
        jdbc.update(
            "UPDATE users SET nickname = ?, avatar_url = COALESCE(?, avatar_url), updated_at = CURRENT_TIMESTAMP(3) WHERE id = ?",
            nickname.trim(),
            avatarUrl,
            row.id()
        );
        row = new UserMiniRow(row.id(), row.openid(), nickname.trim(), avatarUrl != null ? avatarUrl : row.avatarUrl());
      } else if (avatarUrl != null && !avatarUrl.isBlank()) {
        jdbc.update(
            "UPDATE users SET avatar_url = ?, updated_at = CURRENT_TIMESTAMP(3) WHERE id = ?",
            avatarUrl.trim(),
            row.id()
        );
        row = new UserMiniRow(row.id(), row.openid(), row.nickname(), avatarUrl.trim());
      }
      String token = jwtService.createToken(row.id(), "openid:" + row.openid());
      return ResponseEntity.ok(new MiniappAuthResponse(
          token,
          row.id(),
          row.openid(),
          row.nickname(),
          row.avatarUrl()
      ));
    } catch (EmptyResultDataAccessException e) {
      SimpleJdbcInsert insert = new SimpleJdbcInsert(jdbc)
          .withTableName("users")
          .usingColumns("openid", "nickname", "avatar_url")
          .usingGeneratedKeyColumns("id");
      try {
        Map<String, Object> cols = new LinkedHashMap<>();
        cols.put("openid", openId);
        cols.put("nickname", nickname == null || nickname.isBlank() ? null : nickname.trim());
        cols.put("avatar_url", avatarUrl == null || avatarUrl.isBlank() ? null : avatarUrl.trim());
        Number id = insert.executeAndReturnKey(cols);
        String token = jwtService.createToken(id.longValue(), "openid:" + openId);
        return ResponseEntity.ok(new MiniappAuthResponse(
            token,
            id.longValue(),
            openId,
            nickname == null ? null : nickname.trim(),
            avatarUrl == null ? null : avatarUrl.trim()
        ));
      } catch (DuplicateKeyException ex) {
        return miniappLogin(jdbc, openId, nickname, avatarUrl);
      }
    }
  }

  private ResponseEntity<?> emailPasswordLogin(JdbcTemplate jdbcTemplate, LoginRequest req) {
    String email = req.email().trim().toLowerCase(Locale.ROOT);

    UserRow row;
    try {
      row = jdbcTemplate.queryForObject(
          "SELECT id, email, password_hash FROM users WHERE email = ?",
          (rs, n) -> new UserRow(rs.getLong("id"), rs.getString("email"), rs.getString("password_hash")),
          email
      );
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
          "error", "INVALID_CREDENTIALS"
      ));
    }

    if (row.passwordHash() == null || !passwordHasher.matches(req.password(), row.passwordHash())) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
          "error", "INVALID_CREDENTIALS"
      ));
    }

    String token = jwtService.createToken(row.id(), row.email());
    return ResponseEntity.ok(new AuthResponse(row.id(), row.email(), token));
  }

  @GetMapping("/me")
  public ResponseEntity<?> me(@AuthenticationPrincipal UserPrincipal principal) {
    if (principal == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
          "error", "UNAUTHORIZED"
      ));
    }
    JdbcTemplate jdbc = jdbcTemplateProvider.getIfAvailable();
    if (jdbc == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "error", "DB_NOT_CONFIGURED"
      ));
    }
    try {
      MeRow row = jdbc.queryForObject(
          "SELECT id, email, openid, nickname, avatar_url FROM users WHERE id = ?",
          (rs, n) -> new MeRow(
              rs.getLong("id"),
              rs.getString("email"),
              rs.getString("openid"),
              rs.getString("nickname"),
              rs.getString("avatar_url")
          ),
          principal.userId()
      );
      return ResponseEntity.ok(new MeResponse(
          row.id(),
          row.openid(),
          row.nickname(),
          row.avatarUrl(),
          row.email()
      ));
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "USER_NOT_FOUND"));
    }
  }

  private record UserRow(long id, String email, String passwordHash) {}

  private record UserMiniRow(long id, String openid, String nickname, String avatarUrl) {}

  private record MeRow(long id, String email, String openid, String nickname, String avatarUrl) {}
}
