package com.ghq.backend.controller;

import com.ghq.backend.common.Result;
import com.ghq.backend.dto.request.RemoteCommandBatchRequest;
import com.ghq.backend.dto.request.RemoteCommandRequest;
import com.ghq.backend.dto.response.RemoteCommandBatchResponse;
import com.ghq.backend.dto.response.RemoteCommandRecordResponse;
import com.ghq.backend.dto.response.RemoteCommandResponse;
import com.ghq.backend.service.RemoteCommandService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 远程命令接口。
 */
@RestController
@RequestMapping("/api/device")
public class RemoteCommandController {

    private final RemoteCommandService remoteCommandService;

    public RemoteCommandController(RemoteCommandService remoteCommandService) {
        this.remoteCommandService = remoteCommandService;
    }

    /**
     * 预留下发远程命令接口。
     *
     * @param request 请求
     * @return 响应
     */
    @PostMapping("/remote-command")
    public Result<RemoteCommandResponse> remoteCommand(@Validated @RequestBody RemoteCommandRequest request) {
        return Result.success(remoteCommandService.submit(request));
    }

    /**
     * 批量下发远程命令。
     *
     * @param request 请求
     * @return 响应
     */
    @PostMapping("/remote-command/batch")
    public Result<RemoteCommandBatchResponse> remoteCommandBatch(@Validated @RequestBody RemoteCommandBatchRequest request) {
        return Result.success(remoteCommandService.submitBatch(request));
    }

    /**
     * 查询远程命令记录详情。
     *
     * @param commandId 命令 ID
     * @return 命令记录
     */
    @GetMapping("/remote-command/{commandId}")
    public Result<RemoteCommandRecordResponse> remoteCommandDetail(@PathVariable String commandId) {
        return Result.success(remoteCommandService.getRecord(commandId));
    }

    /**
     * 查询批次命令记录。
     *
     * @param batchId 批次 ID
     * @return 命令记录
     */
    @GetMapping("/remote-command/batch/{batchId}")
    public Result<List<RemoteCommandRecordResponse>> remoteCommandBatchDetail(@PathVariable String batchId) {
        return Result.success(remoteCommandService.listBatchRecords(batchId));
    }

    /**
     * 查询设备的远程命令记录列表。
     *
     * @param deviceUuid 设备 UUID
     * @param limit      返回条数，默认 20，最大 100
     * @return 记录列表
     */
    @GetMapping("/{deviceUuid}/remote-command/list")
    public Result<List<RemoteCommandRecordResponse>> remoteCommandList(@PathVariable String deviceUuid,
                                                                       @RequestParam(required = false) Integer limit) {
        return Result.success(remoteCommandService.listRecords(deviceUuid, limit));
    }
}
