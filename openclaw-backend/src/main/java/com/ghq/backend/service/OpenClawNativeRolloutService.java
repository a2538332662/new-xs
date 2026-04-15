package com.ghq.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ghq.backend.context.AuthContext;
import com.ghq.backend.dto.request.RemoteCommandRequest;
import com.ghq.backend.dto.response.OpenClawNativeStatusResponse;
import com.ghq.backend.entity.DeviceConfig;
import com.ghq.backend.entity.DeviceInfo;
import com.ghq.backend.entity.RemoteCommandRecord;
import com.ghq.backend.enums.OpenClawDeliveryModeEnum;
import com.ghq.backend.enums.OpenClawNativeApplyStatusEnum;
import com.ghq.backend.exception.BusinessException;
import com.ghq.backend.mapper.DeviceConfigMapper;
import com.ghq.backend.mapper.DeviceInfoMapper;
import com.ghq.backend.mapper.RemoteCommandRecordMapper;
import com.ghq.backend.redis.model.RemoteCmdResultPayload;
import com.ghq.backend.util.AesCipherUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * OpenClaw 原生配置下发服务。
 */
@Slf4j
@Service
public class OpenClawNativeRolloutService {

    private static final String APPLY_SCRIPT_PATH = "~/.openclaw/bin/apply-native-config.sh";
    private static final String SYSTEM_OPERATOR = "system-native-rollout";
    private static final String WRITE_REASON = "stage_openclaw_native_config";
    private static final String APPLY_REASON = "apply_openclaw_native_config";
    private static final Set<String> IN_PROGRESS_STATUSES = new LinkedHashSet<>(Arrays.asList(
            OpenClawNativeApplyStatusEnum.PENDING.name(),
            OpenClawNativeApplyStatusEnum.WRITING.name(),
            OpenClawNativeApplyStatusEnum.RESTARTING.name()
    ));

    private final DeviceService deviceService;
    private final DeviceInfoMapper deviceInfoMapper;
    private final DeviceConfigMapper deviceConfigMapper;
    private final RemoteCommandRecordMapper remoteCommandRecordMapper;
    private final RemoteCommandDispatchService remoteCommandDispatchService;
    private final OpenClawNativeConfigService openClawNativeConfigService;
    private final AesCipherUtil aesCipherUtil;
    private final ObjectMapper objectMapper;

    public OpenClawNativeRolloutService(DeviceService deviceService,
                                        DeviceInfoMapper deviceInfoMapper,
                                        DeviceConfigMapper deviceConfigMapper,
                                        RemoteCommandRecordMapper remoteCommandRecordMapper,
                                        RemoteCommandDispatchService remoteCommandDispatchService,
                                        OpenClawNativeConfigService openClawNativeConfigService,
                                        AesCipherUtil aesCipherUtil,
                                        ObjectMapper objectMapper) {
        this.deviceService = deviceService;
        this.deviceInfoMapper = deviceInfoMapper;
        this.deviceConfigMapper = deviceConfigMapper;
        this.remoteCommandRecordMapper = remoteCommandRecordMapper;
        this.remoteCommandDispatchService = remoteCommandDispatchService;
        this.openClawNativeConfigService = openClawNativeConfigService;
        this.aesCipherUtil = aesCipherUtil;
        this.objectMapper = objectMapper;
    }

    /**
     * 查询原生配置状态。
     *
     * @param deviceUuid 设备 UUID
     * @return 状态
     */
    public OpenClawNativeStatusResponse getStatus(String deviceUuid) {
        DeviceInfo deviceInfo = deviceService.getBoundDevice(deviceUuid, AuthContext.getUserId());
        DeviceConfig deviceConfig = requireDeviceConfig(deviceInfo.getId());
        return toStatusResponse(deviceInfo.getDeviceUuid(), deviceConfig);
    }

    /**
     * 手动触发原生配置下发。
     *
     * @param deviceUuid 设备 UUID
     * @param force      是否强制重下发
     * @return 当前状态
     */
    @Transactional(rollbackFor = Exception.class)
    public OpenClawNativeStatusResponse applyNow(String deviceUuid, boolean force) {
        DeviceInfo deviceInfo = deviceService.getBoundDevice(deviceUuid, AuthContext.getUserId());
        DeviceConfig deviceConfig = requireDeviceConfig(deviceInfo.getId());

        if (isInProgress(deviceConfig)) {
            return toStatusResponse(deviceInfo.getDeviceUuid(), deviceConfig);
        }

        String providerApiKey = resolveProviderApiKey(deviceConfig);
        String nativeConfigJson = openClawNativeConfigService.buildConfigJson(deviceConfig, providerApiKey);
        if (!force
                && OpenClawDeliveryModeEnum.OPENCLAW_NATIVE.name().equals(deviceConfig.getDeliveryMode())
                && OpenClawNativeApplyStatusEnum.APPLIED.name().equals(deviceConfig.getNativeApplyStatus())
                && nativeConfigJson.equals(deviceConfig.getNativeConfigJson())) {
            return toStatusResponse(deviceInfo.getDeviceUuid(), deviceConfig);
        }

        long nextNativeVersion = deviceConfig.getNativeConfigVersion() == null
                ? 1L
                : deviceConfig.getNativeConfigVersion() + 1;
        String rolloutId = buildRolloutId();

        deviceConfig.setDeliveryMode(OpenClawDeliveryModeEnum.OPENCLAW_NATIVE.name());
        if (!StringUtils.hasText(deviceConfig.getEffectiveDeliveryMode())) {
            deviceConfig.setEffectiveDeliveryMode(OpenClawDeliveryModeEnum.ENV_ONLY.name());
        }
        deviceConfig.setNativeConfigVersion(nextNativeVersion);
        deviceConfig.setNativeRolloutId(rolloutId);
        deviceConfig.setNativeConfigJson(nativeConfigJson);
        deviceConfig.setNativeApplyStatus(OpenClawNativeApplyStatusEnum.PENDING.name());
        deviceConfig.setNativeApplyMessage("原生配置已生成，等待写入设备");
        deviceConfig.setNativeLastCommandId(null);
        deviceConfig.setNativeLastRestartCommandId(null);
        deviceConfig.setNativeLastProbeCommandId(null);
        deviceConfigMapper.updateById(deviceConfig);

        String stageCommandId = dispatchSystemCommand(
                deviceInfo.getDeviceUuid(),
                buildStageRequest(deviceInfo.getDeviceUuid(), rolloutId, nextNativeVersion, nativeConfigJson)
        );
        deviceConfig.setNativeApplyStatus(OpenClawNativeApplyStatusEnum.WRITING.name());
        deviceConfig.setNativeApplyMessage("原生配置写入命令已下发，等待设备回执");
        deviceConfig.setNativeLastCommandId(stageCommandId);
        deviceConfigMapper.updateById(deviceConfig);

        return toStatusResponse(deviceInfo.getDeviceUuid(), deviceConfig);
    }

    /**
     * 手动回退到 ENV_ONLY 模式。
     *
     * @param deviceUuid 设备 UUID
     * @param reason     回退原因
     * @return 当前状态
     */
    @Transactional(rollbackFor = Exception.class)
    public OpenClawNativeStatusResponse rollbackToEnv(String deviceUuid, String reason) {
        DeviceInfo deviceInfo = deviceService.getBoundDevice(deviceUuid, AuthContext.getUserId());
        DeviceConfig deviceConfig = requireDeviceConfig(deviceInfo.getId());

        if (isInProgress(deviceConfig)) {
            throw new BusinessException(409, "当前设备存在进行中的原生下发任务，暂不允许回退");
        }

        deviceConfig.setDeliveryMode(OpenClawDeliveryModeEnum.ENV_ONLY.name());
        deviceConfig.setEffectiveDeliveryMode(OpenClawDeliveryModeEnum.ENV_ONLY.name());
        deviceConfig.setNativeApplyStatus(OpenClawNativeApplyStatusEnum.ROLLED_BACK.name());
        deviceConfig.setNativeApplyMessage(StringUtils.hasText(reason) ? reason.trim() : "已手动回退到 ENV_ONLY 模式");
        deviceConfigMapper.updateById(deviceConfig);
        return toStatusResponse(deviceInfo.getDeviceUuid(), deviceConfig);
    }

    /**
     * 处理远程命令结果并推进 rollout。
     *
     * @param deviceUuid 设备 UUID
     * @param payload    结果载荷
     */
    @Transactional(rollbackFor = Exception.class)
    public void handleCommandResult(String deviceUuid, RemoteCmdResultPayload payload) {
        DeviceInfo deviceInfo = getDeviceInfoByUuid(deviceUuid);
        DeviceConfig deviceConfig = findDeviceConfig(deviceInfo.getId());
        if (deviceConfig == null || !StringUtils.hasText(deviceConfig.getNativeRolloutId())) {
            return;
        }
        if (payload == null || !StringUtils.hasText(payload.getCommandId())) {
            return;
        }
        if (!isTerminalResult(payload)) {
            return;
        }

        if (payload.getCommandId().equals(deviceConfig.getNativeLastCommandId())) {
            handleStageResult(deviceInfo, deviceConfig, payload);
            return;
        }
        if (payload.getCommandId().equals(deviceConfig.getNativeLastRestartCommandId())) {
            handleApplyResult(deviceInfo, deviceConfig, payload);
        }
    }

    private void handleStageResult(DeviceInfo deviceInfo, DeviceConfig deviceConfig, RemoteCmdResultPayload payload) {
        if (!OpenClawNativeApplyStatusEnum.WRITING.name().equals(deviceConfig.getNativeApplyStatus())) {
            return;
        }
        if (!isCommandSuccess(payload)) {
            deviceConfig.setNativeApplyStatus(OpenClawNativeApplyStatusEnum.FAILED.name());
            deviceConfig.setNativeApplyMessage(resolveCommandMessage(payload, "原生配置写入失败"));
            deviceConfigMapper.updateById(deviceConfig);
            return;
        }

        String restartCommandId = dispatchSystemCommand(
                deviceInfo.getDeviceUuid(),
                buildApplyRequest(deviceInfo.getDeviceUuid(), deviceConfig.getNativeRolloutId(), deviceConfig.getNativeConfigVersion())
        );
        deviceConfig.setNativeApplyStatus(OpenClawNativeApplyStatusEnum.RESTARTING.name());
        deviceConfig.setNativeApplyMessage("原生配置应用命令已下发，等待设备回执");
        deviceConfig.setNativeLastRestartCommandId(restartCommandId);
        deviceConfigMapper.updateById(deviceConfig);
    }

    private void handleApplyResult(DeviceInfo deviceInfo, DeviceConfig deviceConfig, RemoteCmdResultPayload payload) {
        if (!OpenClawNativeApplyStatusEnum.RESTARTING.name().equals(deviceConfig.getNativeApplyStatus())) {
            return;
        }
        String message = resolveCommandMessage(payload, "原生配置应用失败");
        if (isCommandSuccess(payload)) {
            deviceConfig.setNativeApplyStatus(OpenClawNativeApplyStatusEnum.APPLIED.name());
            deviceConfig.setDeliveryMode(OpenClawDeliveryModeEnum.OPENCLAW_NATIVE.name());
            deviceConfig.setEffectiveDeliveryMode(OpenClawDeliveryModeEnum.OPENCLAW_NATIVE.name());
            deviceConfig.setNativeLastAppliedVersion(deviceConfig.getNativeConfigVersion());
            deviceConfig.setNativeLastAppliedTime(LocalDateTime.now());
            deviceConfig.setNativeApplyMessage(message);
            deviceConfigMapper.updateById(deviceConfig);
            log.info("openclaw native rollout applied, deviceUuid={}, rolloutId={}, version={}",
                    deviceInfo.getDeviceUuid(), deviceConfig.getNativeRolloutId(), deviceConfig.getNativeConfigVersion());
            return;
        }

        if (payload.getExitCode() != null && (payload.getExitCode() == 13 || payload.getExitCode() == 14)) {
            deviceConfig.setNativeApplyStatus(OpenClawNativeApplyStatusEnum.ROLLED_BACK.name());
            deviceConfig.setDeliveryMode(OpenClawDeliveryModeEnum.ENV_ONLY.name());
            deviceConfig.setEffectiveDeliveryMode(OpenClawDeliveryModeEnum.ENV_ONLY.name());
        } else {
            deviceConfig.setNativeApplyStatus(OpenClawNativeApplyStatusEnum.FAILED.name());
        }
        deviceConfig.setNativeApplyMessage(message);
        deviceConfigMapper.updateById(deviceConfig);
    }

    private RemoteCommandRequest buildStageRequest(String deviceUuid,
                                                   String rolloutId,
                                                   Long nativeConfigVersion,
                                                   String nativeConfigJson) {
        RemoteCommandRequest request = new RemoteCommandRequest();
        request.setDeviceUuid(deviceUuid);
        request.setCommand("/bin/sh");
        request.setArgs(Arrays.asList("-lc", buildWriteScript(rolloutId, nativeConfigJson)));
        request.setTimeoutSec(30);
        request.setOperator(SYSTEM_OPERATOR);
        request.setReason(WRITE_REASON + "#" + nativeConfigVersion);
        return request;
    }

    private RemoteCommandRequest buildApplyRequest(String deviceUuid, String rolloutId, Long nativeConfigVersion) {
        RemoteCommandRequest request = new RemoteCommandRequest();
        request.setDeviceUuid(deviceUuid);
        request.setCommand(APPLY_SCRIPT_PATH);
        request.setArgs(Arrays.asList(buildTempPath(rolloutId), rolloutId, String.valueOf(nativeConfigVersion)));
        request.setTimeoutSec(30);
        request.setOperator(SYSTEM_OPERATOR);
        request.setReason(APPLY_REASON + "#" + nativeConfigVersion);
        return request;
    }

    private String buildWriteScript(String rolloutId, String nativeConfigJson) {
        return "mkdir -p /tmp && cat <<'EOF' > " + buildTempPath(rolloutId) + "\n"
                + nativeConfigJson + "\nEOF\n";
    }

    private String buildTempPath(String rolloutId) {
        return "/tmp/openclaw-native-" + rolloutId + ".json";
    }

    private String dispatchSystemCommand(String deviceUuid, RemoteCommandRequest request) {
        String commandId = UUID.randomUUID().toString();
        RemoteCommandRecord record = new RemoteCommandRecord();
        record.setDeviceUuid(deviceUuid);
        record.setCommandId(commandId);
        record.setCommandText(joinCommandText(request));
        record.setTimeoutSec(request.getTimeoutSec());
        record.setOperator(request.getOperator());
        record.setReason(request.getReason());
        record.setStatus("sent");
        record.setMessage("remote_cmd已下发，等待设备回执");
        remoteCommandRecordMapper.insert(record);
        remoteCommandDispatchService.dispatch(deviceUuid, commandId, request, request.getOperator());
        return commandId;
    }

    private String joinCommandText(RemoteCommandRequest request) {
        StringBuilder builder = new StringBuilder(request.getCommand());
        if (request.getArgs() != null) {
            for (String arg : request.getArgs()) {
                if (StringUtils.hasText(arg)) {
                    builder.append(' ').append(arg);
                }
            }
        }
        return builder.toString();
    }

    private String resolveProviderApiKey(DeviceConfig deviceConfig) {
        if (StringUtils.hasText(deviceConfig.getProviderApiKeyCiphertext())) {
            return aesCipherUtil.decrypt(deviceConfig.getProviderApiKeyCiphertext());
        }
        if (StringUtils.hasText(deviceConfig.getApiKeyCiphertext())) {
            return aesCipherUtil.decrypt(deviceConfig.getApiKeyCiphertext());
        }
        throw new BusinessException(400, "缺少 providerApiKey，无法执行原生下发");
    }

    private boolean isInProgress(DeviceConfig deviceConfig) {
        return deviceConfig != null && IN_PROGRESS_STATUSES.contains(deviceConfig.getNativeApplyStatus());
    }

    private boolean isCommandSuccess(RemoteCmdResultPayload payload) {
        return payload != null
                && "success".equalsIgnoreCase(payload.getStatus())
                && (payload.getExitCode() == null || payload.getExitCode() == 0);
    }

    private boolean isTerminalResult(RemoteCmdResultPayload payload) {
        if (payload == null) {
            return false;
        }
        if (payload.getFinishedAt() != null) {
            return true;
        }
        String status = payload.getStatus();
        return "success".equalsIgnoreCase(status)
                || "failed".equalsIgnoreCase(status)
                || "timeout".equalsIgnoreCase(status)
                || "rejected".equalsIgnoreCase(status);
    }

    private String resolveCommandMessage(RemoteCmdResultPayload payload, String defaultMessage) {
        if (payload == null) {
            return defaultMessage;
        }
        if (StringUtils.hasText(payload.getMessage())) {
            return payload.getMessage().trim();
        }
        String stdout = payload.getStdout();
        if (StringUtils.hasText(stdout)) {
            try {
                JsonNode node = objectMapper.readTree(stdout);
                String structured = buildStructuredMessage(node);
                if (StringUtils.hasText(structured)) {
                    return structured;
                }
            } catch (Exception ignored) {
                return stdout.length() > 200 ? stdout.substring(0, 200) : stdout;
            }
        }
        if (StringUtils.hasText(payload.getErrorMessage())) {
            return payload.getErrorMessage().trim();
        }
        return defaultMessage;
    }

    private String buildStructuredMessage(JsonNode node) {
        if (node == null || node.isMissingNode()) {
            return null;
        }
        String message = textValue(node, "message");
        String stage = textValue(node, "stage");
        String backupPath = textValue(node, "backupPath");

        StringBuilder builder = new StringBuilder();
        if (StringUtils.hasText(message)) {
            builder.append(message.trim());
        }
        if (StringUtils.hasText(stage)) {
            if (builder.length() > 0) {
                builder.append(" | ");
            }
            builder.append("stage=").append(stage.trim());
        }
        if (StringUtils.hasText(backupPath)) {
            if (builder.length() > 0) {
                builder.append(" | ");
            }
            builder.append("backupPath=").append(backupPath.trim());
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    private String textValue(JsonNode node, String fieldName) {
        if (node == null || !node.hasNonNull(fieldName)) {
            return null;
        }
        String value = node.get(fieldName).asText();
        return StringUtils.hasText(value) ? value : null;
    }

    private OpenClawNativeStatusResponse toStatusResponse(String deviceUuid, DeviceConfig deviceConfig) {
        return OpenClawNativeStatusResponse.builder()
                .deviceUuid(deviceUuid)
                .deliveryMode(defaultIfBlank(deviceConfig.getDeliveryMode(), OpenClawDeliveryModeEnum.ENV_ONLY.name()))
                .effectiveDeliveryMode(defaultIfBlank(deviceConfig.getEffectiveDeliveryMode(), OpenClawDeliveryModeEnum.ENV_ONLY.name()))
                .nativeApplyStatus(defaultIfBlank(deviceConfig.getNativeApplyStatus(), OpenClawNativeApplyStatusEnum.IDLE.name()))
                .nativeApplyMessage(deviceConfig.getNativeApplyMessage())
                .nativeLastAppliedTime(deviceConfig.getNativeLastAppliedTime())
                .nativeRolloutId(deviceConfig.getNativeRolloutId())
                .nativeLastCommandId(deviceConfig.getNativeLastCommandId())
                .nativeLastRestartCommandId(deviceConfig.getNativeLastRestartCommandId())
                .nativeLastProbeCommandId(deviceConfig.getNativeLastProbeCommandId())
                .nativeConfigVersion(deviceConfig.getNativeConfigVersion())
                .nativeLastAppliedVersion(deviceConfig.getNativeLastAppliedVersion())
                .configVersion(deviceConfig.getConfigVersion())
                .build();
    }

    private String defaultIfBlank(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }

    private DeviceConfig requireDeviceConfig(Long deviceId) {
        DeviceConfig deviceConfig = findDeviceConfig(deviceId);
        if (deviceConfig == null) {
            throw new BusinessException(404, "设备尚未配置");
        }
        return deviceConfig;
    }

    private DeviceConfig findDeviceConfig(Long deviceId) {
        return deviceConfigMapper.selectOne(new LambdaQueryWrapper<DeviceConfig>()
                .eq(DeviceConfig::getDeviceId, deviceId)
                .last("limit 1"));
    }

    private DeviceInfo getDeviceInfoByUuid(String deviceUuid) {
        DeviceInfo deviceInfo = deviceInfoMapper.selectOne(new LambdaQueryWrapper<DeviceInfo>()
                .eq(DeviceInfo::getDeviceUuid, deviceUuid)
                .last("limit 1"));
        if (deviceInfo == null) {
            throw new BusinessException(404, "设备不存在");
        }
        return deviceInfo;
    }

    private String buildRolloutId() {
        return "rollout-" + UUID.randomUUID().toString().replace("-", "");
    }
}
