package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

/**
 * mock 开通响应。
 */
@Data
@Builder
public class MockActivateKeyResponse {

    private AccountCapabilityResponse capability;
    private Integer syncedDeviceCount;
    private Integer pushedDeviceCount;
}
