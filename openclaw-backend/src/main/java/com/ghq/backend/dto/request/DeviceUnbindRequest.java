package com.ghq.backend.dto.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 设备解绑请求。
 */
@Data
public class DeviceUnbindRequest {

    @NotBlank(message = "deviceUuid不能为空")
    private String deviceUuid;
}
