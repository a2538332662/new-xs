package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * OpenClaw 原生配置状态响应。
 */
@Data
@Builder
public class OpenClawNativeStatusResponse {

    private String deviceUuid;
    private String deliveryMode;
    private String effectiveDeliveryMode;
    private String nativeApplyStatus;
    private String nativeApplyMessage;
    private LocalDateTime nativeLastAppliedTime;
    private String nativeRolloutId;
    private String nativeLastCommandId;
    private String nativeLastRestartCommandId;
    private String nativeLastProbeCommandId;
    private Long nativeConfigVersion;
    private Long nativeLastAppliedVersion;
    private Long configVersion;
}
