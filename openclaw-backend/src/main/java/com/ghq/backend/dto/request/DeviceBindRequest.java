package com.ghq.backend.dto.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 设备绑定请求。
 */
@Data
public class DeviceBindRequest {

    @NotBlank(message = "deviceUuid不能为空")
    private String deviceUuid;

    private String deviceName;
}
