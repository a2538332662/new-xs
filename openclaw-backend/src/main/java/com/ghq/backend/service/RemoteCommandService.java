package com.ghq.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ghq.backend.context.AuthContext;
import com.ghq.backend.dto.request.RemoteCommandBatchRequest;
import com.ghq.backend.dto.request.RemoteCommandRequest;
import com.ghq.backend.dto.response.RemoteCommandBatchItemResponse;
import com.ghq.backend.dto.response.RemoteCommandBatchResponse;
import com.ghq.backend.dto.response.RemoteCommandRecordResponse;
import com.ghq.backend.dto.response.RemoteCommandResponse;
import com.ghq.backend.entity.RemoteCommandRecord;
import com.ghq.backend.exception.BusinessException;
import com.ghq.backend.mapper.RemoteCommandRecordMapper;
import com.ghq.backend.redis.model.RemoteCmdResultPayload;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.LinkedHashSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 远程命令服务。
 */
@Slf4j
@Service
public class RemoteCommandService {

    private final DeviceService deviceService;
    private final RemoteCommandRecordMapper remoteCommandRecordMapper;
    private final RemoteCommandDispatchService remoteCommandDispatchService;
    private final OpenClawNativeRolloutService openClawNativeRolloutService;
    private final Map<String, String> commandDeviceIndex = new ConcurrentHashMap<>();

    public RemoteCommandService(DeviceService deviceService,
                                RemoteCommandRecordMapper remoteCommandRecordMapper,
                                RemoteCommandDispatchService remoteCommandDispatchService,
                                OpenClawNativeRolloutService openClawNativeRolloutService) {
        this.deviceService = deviceService;
        this.remoteCommandRecordMapper = remoteCommandRecordMapper;
        this.remoteCommandDispatchService = remoteCommandDispatchService;
        this.openClawNativeRolloutService = openClawNativeRolloutService;
    }

    /**
     * 下发远程命令。
     *
     * @param request 请求
     * @return 响应
     */
    public RemoteCommandResponse submit(RemoteCommandRequest request) {
        String operator = resolveOperator(request.getOperator());
        String commandId = dispatchSingle(request.getDeviceUuid(), request, operator, null);
        log.info("remote command published, userId={}, deviceUuid={}, commandId={}, command={}",
                AuthContext.getUserId(), request.getDeviceUuid(), commandId, joinCommandText(request));
        return RemoteCommandResponse.builder()
                .commandId(commandId)
                .status("sent")
                .message("remote_cmd已下发，等待设备回执")
                .build();
    }

    public RemoteCommandBatchResponse submitBatch(RemoteCommandBatchRequest request) {
        if (request.getDeviceUuids() == null || request.getDeviceUuids().isEmpty()) {
            throw new BusinessException(400, "deviceUuids不能为空");
        }
        String batchId = "batch-" + UUID.randomUUID();
        String operator = resolveOperator(request.getOperator());
        RemoteCommandRequest singleRequest = toSingleRequest(request);
        List<RemoteCommandBatchItemResponse> items = new LinkedHashSet<>(request.getDeviceUuids()).stream()
                .map(deviceUuid -> {
                    String commandId = dispatchSingle(deviceUuid, singleRequest, operator, batchId);
                    return RemoteCommandBatchItemResponse.builder()
                            .deviceUuid(deviceUuid)
                            .commandId(commandId)
                            .status("sent")
                            .build();
                })
                .collect(Collectors.toList());
        return RemoteCommandBatchResponse.builder()
                .batchId(batchId)
                .totalCount(items.size())
                .items(items)
                .build();
    }

    /**
     * 处理设备上报的命令执行结果。
     *
     * @param deviceUuid 设备 UUID
     * @param payload    结果载荷
     */
    public void handleResult(String deviceUuid, RemoteCmdResultPayload payload) {
        if (payload == null || payload.getCommandId() == null || payload.getCommandId().trim().isEmpty()) {
            log.warn("ignore remote command result, missing commandId, deviceUuid={}", deviceUuid);
            return;
        }
        String indexedDevice = commandDeviceIndex.get(payload.getCommandId());
        if (indexedDevice != null && !indexedDevice.equals(deviceUuid)) {
            log.warn("remote command result device mismatch, commandId={}, expectedDeviceUuid={}, actualDeviceUuid={}",
                    payload.getCommandId(), indexedDevice, deviceUuid);
        }
        if (payload.getFinishedAt() != null || "success".equals(payload.getStatus())
                || "failed".equals(payload.getStatus()) || "timeout".equals(payload.getStatus())
                || "rejected".equals(payload.getStatus())) {
            commandDeviceIndex.remove(payload.getCommandId());
        }
        log.info("remote command result received, deviceUuid={}, commandId={}, status={}, exitCode={}, durationMs={}, errorCode={}",
                deviceUuid,
                payload.getCommandId(),
                payload.getStatus(),
                payload.getExitCode(),
                payload.getDurationMs(),
                payload.getErrorCode());
        upsertResultRecord(deviceUuid, payload);
        openClawNativeRolloutService.handleCommandResult(deviceUuid, payload);
    }

    /**
     * 按命令 ID 查询记录。
     *
     * @param commandId 命令 ID
     * @return 记录详情
     */
    public RemoteCommandRecordResponse getRecord(String commandId) {
        RemoteCommandRecord record = remoteCommandRecordMapper.selectOne(new LambdaQueryWrapper<RemoteCommandRecord>()
                .eq(RemoteCommandRecord::getCommandId, commandId)
                .last("limit 1"));
        if (record == null) {
            throw new BusinessException(404, "命令记录不存在");
        }
        deviceService.getBoundDevice(record.getDeviceUuid(), AuthContext.getUserId());
        return toResponse(record);
    }

    /**
     * 按设备查询命令记录。
     *
     * @param deviceUuid 设备 UUID
     * @param limit      返回条数
     * @return 记录列表
     */
    public List<RemoteCommandRecordResponse> listRecords(String deviceUuid, Integer limit) {
        deviceService.getBoundDevice(deviceUuid, AuthContext.getUserId());
        int safeLimit = limit == null ? 20 : Math.max(1, Math.min(100, limit));
        List<RemoteCommandRecord> records = remoteCommandRecordMapper.selectList(new LambdaQueryWrapper<RemoteCommandRecord>()
                .eq(RemoteCommandRecord::getDeviceUuid, deviceUuid)
                .orderByDesc(RemoteCommandRecord::getId)
                .last("limit " + safeLimit));
        return records.stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<RemoteCommandRecordResponse> listBatchRecords(String batchId) {
        if (batchId == null || batchId.trim().isEmpty()) {
            throw new BusinessException(400, "batchId不能为空");
        }
        List<RemoteCommandRecord> records = remoteCommandRecordMapper.selectList(new LambdaQueryWrapper<RemoteCommandRecord>()
                .eq(RemoteCommandRecord::getBatchId, batchId.trim())
                .orderByDesc(RemoteCommandRecord::getId));
        if (records.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        for (RemoteCommandRecord record : records) {
            deviceService.getBoundDevice(record.getDeviceUuid(), AuthContext.getUserId());
        }
        return records.stream().map(this::toResponse).collect(Collectors.toList());
    }

    private void upsertResultRecord(String deviceUuid, RemoteCmdResultPayload payload) {
        RemoteCommandRecord record = remoteCommandRecordMapper.selectOne(new LambdaQueryWrapper<RemoteCommandRecord>()
                .eq(RemoteCommandRecord::getCommandId, payload.getCommandId())
                .last("limit 1"));
        if (record == null) {
            record = new RemoteCommandRecord();
            record.setDeviceUuid(deviceUuid);
            record.setCommandId(payload.getCommandId());
            record.setStatus(defaultStatus(payload.getStatus()));
            applyResultFields(record, payload);
            remoteCommandRecordMapper.insert(record);
            return;
        }
        record.setStatus(defaultStatus(payload.getStatus()));
        applyResultFields(record, payload);
        remoteCommandRecordMapper.updateById(record);
    }

    private void applyResultFields(RemoteCommandRecord record, RemoteCmdResultPayload payload) {
        record.setExitCode(payload.getExitCode());
        record.setStdoutText(payload.getStdout());
        record.setStderrText(payload.getStderr());
        record.setStdoutTruncated(toInt(payload.getStdoutTruncated()));
        record.setStderrTruncated(toInt(payload.getStderrTruncated()));
        record.setStartedAt(payload.getStartedAt());
        record.setFinishedAt(payload.getFinishedAt());
        record.setDurationMs(payload.getDurationMs());
        record.setMessage(payload.getMessage());
        record.setErrorCode(payload.getErrorCode());
        record.setErrorMessage(payload.getErrorMessage());
    }

    private RemoteCommandRecordResponse toResponse(RemoteCommandRecord record) {
        return RemoteCommandRecordResponse.builder()
                .deviceUuid(record.getDeviceUuid())
                .commandId(record.getCommandId())
                .batchId(record.getBatchId())
                .commandText(record.getCommandText())
                .timeoutSec(record.getTimeoutSec())
                .operator(record.getOperator())
                .reason(record.getReason())
                .status(record.getStatus())
                .exitCode(record.getExitCode())
                .stdoutText(record.getStdoutText())
                .stderrText(record.getStderrText())
                .stdoutTruncated(toBool(record.getStdoutTruncated()))
                .stderrTruncated(toBool(record.getStderrTruncated()))
                .startedAt(record.getStartedAt())
                .finishedAt(record.getFinishedAt())
                .durationMs(record.getDurationMs())
                .message(record.getMessage())
                .errorCode(record.getErrorCode())
                .errorMessage(record.getErrorMessage())
                .createTime(record.getCreateTime())
                .updateTime(record.getUpdateTime())
                .build();
    }

    private String defaultStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            return "unknown";
        }
        return status.trim();
    }

    private String joinCommandText(RemoteCommandRequest request) {
        StringBuilder builder = new StringBuilder(request.getCommand());
        if (request.getArgs() != null) {
            for (String arg : request.getArgs()) {
                if (arg == null || arg.trim().isEmpty()) {
                    continue;
                }
                builder.append(' ').append(arg);
            }
        }
        if (request.getWorkDir() != null && !request.getWorkDir().trim().isEmpty()) {
            builder.append(" [cwd=").append(request.getWorkDir().trim()).append(']');
        }
        return builder.toString();
    }

    private String resolveOperator(String operator) {
        if (operator == null || operator.trim().isEmpty()) {
            return "user-" + AuthContext.getUserId();
        }
        return operator;
    }

    private RemoteCommandRequest toSingleRequest(RemoteCommandBatchRequest request) {
        RemoteCommandRequest singleRequest = new RemoteCommandRequest();
        singleRequest.setCommand(request.getCommand());
        singleRequest.setArgs(request.getArgs());
        singleRequest.setTimeoutSec(request.getTimeoutSec());
        singleRequest.setWorkDir(request.getWorkDir());
        singleRequest.setOperator(request.getOperator());
        singleRequest.setReason(request.getReason());
        return singleRequest;
    }

    private String dispatchSingle(String deviceUuid, RemoteCommandRequest request, String operator, String batchId) {
        deviceService.getBoundDevice(deviceUuid, AuthContext.getUserId());
        String commandId = UUID.randomUUID().toString();
        RemoteCommandRecord record = new RemoteCommandRecord();
        record.setDeviceUuid(deviceUuid);
        record.setCommandId(commandId);
        record.setBatchId(batchId);
        record.setCommandText(joinCommandText(request));
        record.setTimeoutSec(request.getTimeoutSec());
        record.setOperator(operator);
        record.setReason(request.getReason());
        record.setStatus("sent");
        record.setMessage("remote_cmd已下发，等待设备回执");
        remoteCommandRecordMapper.insert(record);
        remoteCommandDispatchService.dispatch(deviceUuid, commandId, request, operator);
        commandDeviceIndex.put(commandId, deviceUuid);
        return commandId;
    }

    private Integer toInt(Boolean value) {
        if (value == null) {
            return null;
        }
        return Boolean.TRUE.equals(value) ? 1 : 0;
    }

    private Boolean toBool(Integer value) {
        if (value == null) {
            return null;
        }
        return Objects.equals(value, 1);
    }
}
