package com.clashcube.api.controller;

import com.clashcube.api.dto.ApiResult;
import com.clashcube.api.dto.device.DeviceDtos.DeviceBindRequest;
import com.clashcube.api.dto.device.DeviceDtos.DeviceDetailResponse;
import com.clashcube.api.dto.device.DeviceDtos.DeviceListItem;
import com.clashcube.api.dto.device.DeviceDtos.DeviceUnbindRequest;
import com.clashcube.api.security.UserPrincipal;
import jakarta.validation.Valid;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/device")
public class DeviceController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;

  public DeviceController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
  }

  private static Instant ts(Timestamp t) {
    return t == null ? null : t.toInstant();
  }

  @PostMapping("/bind")
  public ResponseEntity<ApiResult<Map<String, Object>>> bind(
      @Valid @RequestBody DeviceBindRequest req,
      @AuthenticationPrincipal UserPrincipal principal
  ) {
    JdbcTemplate jdbc = jdbcTemplateProvider.getIfAvailable();
    if (jdbc == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(ApiResult.fail(503, "DB_NOT_CONFIGURED", null));
    }
    long userId = principal.userId();
    String uuid = req.deviceUuid().trim();
    String name = req.deviceName() == null ? null : req.deviceName().trim();

    try {
      Integer cnt = jdbc.queryForObject(
          "SELECT COUNT(*) FROM user_devices WHERE device_uuid = ? AND user_id <> ?",
          Integer.class,
          uuid,
          userId
      );
      if (cnt != null && cnt > 0) {
        return ResponseEntity.ok(ApiResult.fail(409, "设备已被其他账号绑定", "DEVICE_BOUND_TO_OTHER_USER"));
      }
    } catch (EmptyResultDataAccessException ignored) {
      // ignore
    }

    int updated = jdbc.update(
        "UPDATE user_devices SET device_name = COALESCE(?, device_name), updated_at = CURRENT_TIMESTAMP(3) "
            + "WHERE user_id = ? AND device_uuid = ?",
        name,
        userId,
        uuid
    );
    if (updated == 0) {
      SimpleJdbcInsert insert = new SimpleJdbcInsert(jdbc)
          .withTableName("user_devices")
          .usingColumns("user_id", "device_uuid", "device_name")
          .usingGeneratedKeyColumns("id");
      try {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("user_id", userId);
        row.put("device_uuid", uuid);
        row.put("device_name", name);
        insert.execute(row);
      } catch (DuplicateKeyException e) {
        return ResponseEntity.ok(ApiResult.fail(409, "设备已绑定", "ALREADY_BOUND"));
      }
    }
    return ResponseEntity.ok(ApiResult.ok(Map.of()));
  }

  @PostMapping("/unbind")
  public ResponseEntity<ApiResult<Map<String, Object>>> unbind(
      @Valid @RequestBody DeviceUnbindRequest req,
      @AuthenticationPrincipal UserPrincipal principal
  ) {
    JdbcTemplate jdbc = jdbcTemplateProvider.getIfAvailable();
    if (jdbc == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(ApiResult.fail(503, "DB_NOT_CONFIGURED", null));
    }
    int n = jdbc.update(
        "DELETE FROM user_devices WHERE user_id = ? AND device_uuid = ?",
        principal.userId(),
        req.deviceUuid().trim()
    );
    if (n == 0) {
      return ResponseEntity.ok(ApiResult.fail(404, "未找到绑定关系", null));
    }
    return ResponseEntity.ok(ApiResult.ok(Map.of()));
  }

  @GetMapping("/list")
  public ResponseEntity<ApiResult<List<DeviceListItem>>> list(@AuthenticationPrincipal UserPrincipal principal) {
    JdbcTemplate jdbc = jdbcTemplateProvider.getIfAvailable();
    if (jdbc == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(ApiResult.fail(503, "DB_NOT_CONFIGURED", null));
    }
    List<DeviceListItem> items = jdbc.query(
        "SELECT device_uuid, device_name, status, activated, last_online_time, last_offline_time, daemon_version "
            + "FROM user_devices WHERE user_id = ? ORDER BY updated_at DESC",
        (rs, rowNum) -> new DeviceListItem(
            rs.getString("device_uuid"),
            rs.getString("device_name"),
            rs.getString("status"),
            rs.getInt("activated"),
            ts(rs.getTimestamp("last_online_time")),
            ts(rs.getTimestamp("last_offline_time")),
            rs.getString("daemon_version")
        ),
        principal.userId()
    );
    return ResponseEntity.ok(ApiResult.ok(items));
  }

  @GetMapping("/{deviceUuid}/detail")
  public ResponseEntity<ApiResult<DeviceDetailResponse>> detail(
      @PathVariable("deviceUuid") String deviceUuid,
      @AuthenticationPrincipal UserPrincipal principal
  ) {
    JdbcTemplate jdbc = jdbcTemplateProvider.getIfAvailable();
    if (jdbc == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(ApiResult.fail(503, "DB_NOT_CONFIGURED", null));
    }
    try {
      DeviceDetailResponse row = jdbc.queryForObject(
          "SELECT device_uuid, device_name, status, activated, last_online_time, last_offline_time, daemon_version "
              + "FROM user_devices WHERE user_id = ? AND device_uuid = ?",
          (rs, rowNum) -> new DeviceDetailResponse(
              rs.getString("device_uuid"),
              rs.getString("device_name"),
              rs.getString("status"),
              rs.getInt("activated"),
              ts(rs.getTimestamp("last_online_time")),
              ts(rs.getTimestamp("last_offline_time")),
              rs.getString("daemon_version"),
              null
          ),
          principal.userId(),
          deviceUuid.trim()
      );
      return ResponseEntity.ok(ApiResult.ok(row));
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.ok(ApiResult.fail(404, "设备不存在或未绑定", null));
    }
  }
}
