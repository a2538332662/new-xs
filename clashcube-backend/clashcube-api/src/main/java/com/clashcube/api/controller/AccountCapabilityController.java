package com.clashcube.api.controller;

import com.clashcube.api.dto.ApiResult;
import com.clashcube.api.dto.account.AccountDtos.CapabilityResponse;
import com.clashcube.api.dto.account.AccountDtos.MockActivateRequest;
import com.clashcube.api.dto.account.AccountDtos.MockActivateResponse;
import com.clashcube.api.security.UserPrincipal;
import jakarta.validation.Valid;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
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
@RequestMapping("/api/account")
public class AccountCapabilityController {
  private static final String DEFAULT_PROVIDER_API_KEY_ENV = "VORTEX_OPENAI_API_KEY";
  private static final String DEFAULT_PROVIDER_API_TYPE = "openai-completions";

  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;

  public AccountCapabilityController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
  }

  private static Instant ts(Timestamp t) {
    return t == null ? null : t.toInstant();
  }

  private static String maskKey(String key) {
    if (key == null || key.length() < 8) {
      return "****";
    }
    return key.substring(0, Math.min(4, key.length())) + "***" + key.substring(key.length() - 4);
  }

  private static String blankToNull(String s) {
    if (s == null || s.isBlank()) {
      return null;
    }
    return s.trim();
  }

  private static final String CAP_SELECT =
      "SELECT capability_status, chat_enabled, api_key_masked, gateway_token_masked, llm_model, "
          + "chat_model, image_model, image_generation_model, video_generation_model, "
          + "provider_base_url, provider_api_type, provider_api_key_env, provider_api_key_masked, "
          + "config_version, last_activated_time "
          + "FROM user_account_capability WHERE user_id = ?";

  private static CapabilityResponse mapCapabilityRow(ResultSet rs, int n) throws SQLException {
    return new CapabilityResponse(
        rs.getString("capability_status"),
        rs.getInt("chat_enabled") != 0,
        rs.getString("api_key_masked"),
        rs.getString("gateway_token_masked"),
        rs.getString("llm_model"),
        rs.getString("chat_model"),
        rs.getString("image_model"),
        rs.getString("image_generation_model"),
        rs.getString("video_generation_model"),
        rs.getString("provider_base_url"),
        rs.getString("provider_api_type"),
        rs.getString("provider_api_key_env"),
        rs.getString("provider_api_key_masked"),
        rs.getObject("config_version") == null ? null : rs.getInt("config_version"),
        ts(rs.getTimestamp("last_activated_time"))
    );
  }

  @GetMapping("/capability")
  public ResponseEntity<ApiResult<CapabilityResponse>> capability(@AuthenticationPrincipal UserPrincipal principal) {
    JdbcTemplate jdbc = jdbcTemplateProvider.getIfAvailable();
    if (jdbc == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(ApiResult.fail(503, "DB_NOT_CONFIGURED", null));
    }
    var rows = jdbc.query(CAP_SELECT, AccountCapabilityController::mapCapabilityRow, principal.userId());
    if (rows.isEmpty()) {
      return ResponseEntity.ok(ApiResult.ok(new CapabilityResponse(
          "NO_KEY",
          false,
          null,
          null,
          null,
          null,
          null,
          null,
          null,
          null,
          null,
          null,
          null,
          null,
          null
      )));
    }
    return ResponseEntity.ok(ApiResult.ok(rows.get(0)));
  }

  @PostMapping("/mock/activate-key")
  public ResponseEntity<ApiResult<MockActivateResponse>> mockActivate(
      @Valid @RequestBody MockActivateRequest req,
      @AuthenticationPrincipal UserPrincipal principal
  ) {
    JdbcTemplate jdbc = jdbcTemplateProvider.getIfAvailable();
    if (jdbc == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(ApiResult.fail(503, "DB_NOT_CONFIGURED", null));
    }
    long userId = principal.userId();
    String apiKey = req.apiKey().trim();
    String llm = req.llmModel().trim();

    String provider = req.providerApiKey();
    if (provider == null || provider.isBlank()) {
      provider = apiKey;
    } else {
      provider = provider.trim();
    }

    String gwTok = req.gatewayToken();
    String gwMasked =
        gwTok == null || gwTok.isBlank() ? "****" : maskKey(gwTok.trim());

    String chatModel = blankToNull(req.chatModel());
    if (chatModel == null) {
      chatModel = llm;
    }

    String imageModel = blankToNull(req.imageModel());
    String imageGenerationModel = blankToNull(req.imageGenerationModel());
    String videoGenerationModel = blankToNull(req.videoGenerationModel());

    String baseUrl = blankToNull(req.providerBaseUrl());

    String apiType = blankToNull(req.providerApiType());
    if (apiType == null) {
      apiType = DEFAULT_PROVIDER_API_TYPE;
    }

    String provEnv = blankToNull(req.providerApiKeyEnv());
    if (provEnv == null) {
      provEnv = DEFAULT_PROVIDER_API_KEY_ENV;
    }

    String apiMasked = maskKey(apiKey);
    String provMasked = maskKey(provider);
    Instant now = Instant.now();

    int updated = jdbc.update(
        "UPDATE user_account_capability SET capability_status = 'KEY_ACTIVE', chat_enabled = 1, "
            + "api_key_masked = ?, gateway_token_masked = ?, llm_model = ?, chat_model = ?, "
            + "image_model = ?, image_generation_model = ?, video_generation_model = ?, "
            + "provider_base_url = ?, provider_api_type = ?, provider_api_key_env = ?, provider_api_key_masked = ?, "
            + "config_version = COALESCE(config_version, 0) + 1, last_activated_time = ?, updated_at = CURRENT_TIMESTAMP(3) "
            + "WHERE user_id = ?",
        apiMasked,
        gwMasked,
        llm,
        chatModel,
        imageModel,
        imageGenerationModel,
        videoGenerationModel,
        baseUrl,
        apiType,
        provEnv,
        provMasked,
        Timestamp.from(now),
        userId
    );
    if (updated == 0) {
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("user_id", userId);
      row.put("capability_status", "KEY_ACTIVE");
      row.put("chat_enabled", 1);
      row.put("api_key_masked", apiMasked);
      row.put("gateway_token_masked", gwMasked);
      row.put("llm_model", llm);
      row.put("chat_model", chatModel);
      row.put("image_model", imageModel);
      row.put("image_generation_model", imageGenerationModel);
      row.put("video_generation_model", videoGenerationModel);
      row.put("provider_base_url", baseUrl);
      row.put("provider_api_type", apiType);
      row.put("provider_api_key_env", provEnv);
      row.put("provider_api_key_masked", provMasked);
      row.put("config_version", 1);
      row.put("last_activated_time", Timestamp.from(now));
      new SimpleJdbcInsert(jdbc)
          .withTableName("user_account_capability")
          .usingColumns(
              "user_id", "capability_status", "chat_enabled", "api_key_masked", "gateway_token_masked",
              "llm_model", "chat_model", "image_model", "image_generation_model", "video_generation_model",
              "provider_base_url", "provider_api_type", "provider_api_key_env", "provider_api_key_masked",
              "config_version", "last_activated_time"
          )
          .execute(row);
    }

    int devices = jdbc.queryForObject(
        "SELECT COUNT(*) FROM user_devices WHERE user_id = ?",
        Integer.class,
        userId
    );

    CapabilityResponse cap = jdbc.queryForObject(CAP_SELECT, AccountCapabilityController::mapCapabilityRow, userId);

    return ResponseEntity.ok(ApiResult.ok(new MockActivateResponse(
        cap,
        devices,
        devices
    )));
  }
}
