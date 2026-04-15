package com.ghq.backend.controller;

import com.ghq.backend.common.Result;
import com.ghq.backend.dto.request.DeviceBindRequest;
import com.ghq.backend.dto.request.DeviceUnbindRequest;
import com.ghq.backend.dto.response.DeviceDetailResponse;
import com.ghq.backend.dto.response.DeviceItemResponse;
import com.ghq.backend.service.DeviceService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 设备接口。
 */
@RestController
@RequestMapping("/api/device")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    /**
     * 绑定设备。
     *
     * @param request 请求
     * @return 结果
     */
    @PostMapping("/bind")
    public Result<Void> bind(@Validated @RequestBody DeviceBindRequest request) {
        deviceService.bind(request);
        return Result.success(null);
    }

    /**
     * 解绑设备。
     *
     * @param request 请求
     * @return 结果
     */
    @PostMapping("/unbind")
    public Result<Void> unbind(@Validated @RequestBody DeviceUnbindRequest request) {
        deviceService.unbind(request);
        return Result.success(null);
    }

    /**
     * 查询设备列表。
     *
     * @return 设备列表
     */
    @GetMapping("/list")
    public Result<List<DeviceItemResponse>> list() {
        return Result.success(deviceService.listMyDevices());
    }

    /**
     * 查询设备详情。
     *
     * @param deviceUuid 设备 UUID
     * @return 设备详情
     */
    @GetMapping("/{deviceUuid}/detail")
    public Result<DeviceDetailResponse> detail(@PathVariable String deviceUuid) {
        return Result.success(deviceService.detail(deviceUuid));
    }
}
