package com.ghq.backend.controller;

import com.ghq.backend.common.Result;
import com.ghq.backend.dto.request.DeviceConfigUpdateRequest;
import com.ghq.backend.dto.response.DeviceConfigResponse;
import com.ghq.backend.dto.response.OpenClawNativeStatusResponse;
import com.ghq.backend.service.DeviceConfigService;
import com.ghq.backend.service.OpenClawNativeRolloutService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 设备配置接口。
 */
@RestController
@RequestMapping("/api/device")
public class DeviceConfigController {

    private final DeviceConfigService deviceConfigService;
    private final OpenClawNativeRolloutService openClawNativeRolloutService;

    public DeviceConfigController(DeviceConfigService deviceConfigService,
                                  OpenClawNativeRolloutService openClawNativeRolloutService) {
        this.deviceConfigService = deviceConfigService;
        this.openClawNativeRolloutService = openClawNativeRolloutService;
    }

    /**
     * 更新设备配置。
     *
     * @param request 请求
     * @return 配置结果
     */
    @PostMapping("/config")
    public Result<DeviceConfigResponse> updateConfig(@Validated @RequestBody DeviceConfigUpdateRequest request) {
        return Result.success(deviceConfigService.updateConfig(request));
    }

    /**
     * 查询设备配置。
     *
     * @param deviceUuid 设备 UUID
     * @return 配置结果
     */
    @GetMapping("/config/{deviceUuid}")
    public Result<DeviceConfigResponse> getConfig(@PathVariable String deviceUuid) {
        return Result.success(deviceConfigService.getConfig(deviceUuid));
    }

    /**
     * 查询原生配置下发状态。
     *
     * @param deviceUuid 设备 UUID
     * @return 原生状态
     */
    @GetMapping("/{deviceUuid}/native-config/status")
    public Result<OpenClawNativeStatusResponse> getNativeStatus(@PathVariable String deviceUuid) {
        return Result.success(openClawNativeRolloutService.getStatus(deviceUuid));
    }

    /**
     * 手动触发原生配置下发。
     *
     * @param deviceUuid 设备 UUID
     * @param force      是否强制重试
     * @return 原生状态
     */
    @PostMapping("/{deviceUuid}/native-config/apply")
    public Result<OpenClawNativeStatusResponse> applyNativeConfig(@PathVariable String deviceUuid,
                                                                  @RequestParam(defaultValue = "false") boolean force) {
        return Result.success(openClawNativeRolloutService.applyNow(deviceUuid, force));
    }

    /**
     * 手动回退到 ENV_ONLY 模式。
     *
     * @param deviceUuid 设备 UUID
     * @param reason     回退原因
     * @return 原生状态
     */
    @PostMapping("/{deviceUuid}/native-config/rollback")
    public Result<OpenClawNativeStatusResponse> rollbackNativeConfig(@PathVariable String deviceUuid,
                                                                     @RequestParam(required = false) String reason) {
        return Result.success(openClawNativeRolloutService.rollbackToEnv(deviceUuid, reason));
    }
}
