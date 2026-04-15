package com.clashcube.api.dto.device;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.Map;

public class DeviceDtos {
  public record DeviceBindRequest(
      @NotBlank String deviceUuid,
      String deviceName
  ) {}

  public record DeviceUnbindRequest(
      @NotBlank String deviceUuid
  ) {}

  public record DeviceListItem(
      String deviceUuid,
      String deviceName,
      String status,
      int activated,
      Instant lastOnlineTime,
      Instant lastOfflineTime,
      String daemonVersion
  ) {}

  /** 详情：config 暂为占位，与 miniapp 文档一致可为 null */
  public record DeviceDetailResponse(
      String deviceUuid,
      String deviceName,
      String status,
      int activated,
      Instant lastOnlineTime,
      Instant lastOfflineTime,
      String daemonVersion,
      @JsonProperty("config") Map<String, Object> config
  ) {}
}
