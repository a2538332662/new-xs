package com.ghq.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ghq.backend.context.AuthContext;
import com.ghq.backend.dto.response.OpenClawNativeStatusResponse;
import com.ghq.backend.entity.DeviceConfig;
import com.ghq.backend.entity.DeviceInfo;
import com.ghq.backend.enums.OpenClawDeliveryModeEnum;
import com.ghq.backend.enums.OpenClawNativeApplyStatusEnum;
import com.ghq.backend.mapper.DeviceConfigMapper;
import com.ghq.backend.mapper.DeviceInfoMapper;
import com.ghq.backend.mapper.RemoteCommandRecordMapper;
import com.ghq.backend.redis.model.RemoteCmdResultPayload;
import com.ghq.backend.util.AesCipherUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpenClawNativeRolloutServiceTest {

    @Mock
    private DeviceService deviceService;
    @Mock
    private DeviceInfoMapper deviceInfoMapper;
    @Mock
    private DeviceConfigMapper deviceConfigMapper;
    @Mock
    private RemoteCommandRecordMapper remoteCommandRecordMapper;
    @Mock
    private RemoteCommandDispatchService remoteCommandDispatchService;
    @Mock
    private OpenClawNativeConfigService openClawNativeConfigService;
    @Mock
    private AesCipherUtil aesCipherUtil;

    private OpenClawNativeRolloutService service;

    @BeforeEach
    void setUp() {
        service = new OpenClawNativeRolloutService(
                deviceService,
                deviceInfoMapper,
                deviceConfigMapper,
                remoteCommandRecordMapper,
                remoteCommandDispatchService,
                openClawNativeConfigService,
                aesCipherUtil,
                new ObjectMapper()
        );
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    @Test
    void shouldSubmitStageCommandWhenApplyNow() {
        AuthContext.setUserId(1L);
        DeviceInfo deviceInfo = new DeviceInfo();
        deviceInfo.setId(11L);
        deviceInfo.setDeviceUuid("dev-1");
        when(deviceService.getBoundDevice("dev-1", 1L)).thenReturn(deviceInfo);

        DeviceConfig deviceConfig = new DeviceConfig();
        deviceConfig.setId(101L);
        deviceConfig.setDeviceId(11L);
        deviceConfig.setApiKeyCiphertext("enc-api");
        deviceConfig.setNativeConfigVersion(3L);
        when(deviceConfigMapper.selectOne(any())).thenReturn(deviceConfig);
        when(aesCipherUtil.decrypt("enc-api")).thenReturn("sk-test");
        when(openClawNativeConfigService.buildConfigJson(deviceConfig, "sk-test")).thenReturn("{\"ok\":true}");

        OpenClawNativeStatusResponse response = service.applyNow("dev-1", false);

        Assertions.assertEquals(OpenClawNativeApplyStatusEnum.WRITING.name(), response.getNativeApplyStatus());
        Assertions.assertEquals(OpenClawDeliveryModeEnum.OPENCLAW_NATIVE.name(), response.getDeliveryMode());
        Assertions.assertEquals(4L, response.getNativeConfigVersion());
        verify(remoteCommandRecordMapper).insert(any());
        verify(remoteCommandDispatchService).dispatch(any(), any(), any(), any());
    }

    @Test
    void shouldIgnoreNonTerminalStageResult() {
        DeviceInfo deviceInfo = new DeviceInfo();
        deviceInfo.setId(11L);
        deviceInfo.setDeviceUuid("dev-1");
        when(deviceInfoMapper.selectOne(any())).thenReturn(deviceInfo);

        DeviceConfig deviceConfig = new DeviceConfig();
        deviceConfig.setId(101L);
        deviceConfig.setDeviceId(11L);
        deviceConfig.setNativeRolloutId("rollout-1");
        deviceConfig.setNativeApplyStatus(OpenClawNativeApplyStatusEnum.WRITING.name());
        deviceConfig.setNativeLastCommandId("cmd-stage");
        when(deviceConfigMapper.selectOne(any())).thenReturn(deviceConfig);

        RemoteCmdResultPayload payload = new RemoteCmdResultPayload();
        payload.setCommandId("cmd-stage");
        payload.setStatus("running");

        service.handleCommandResult("dev-1", payload);

        verify(remoteCommandDispatchService, never()).dispatch(any(), any(), any(), any());
        verify(deviceConfigMapper, never()).updateById(any());
    }

    @Test
    void shouldSubmitApplyScriptAfterStageCommandSucceeds() {
        DeviceInfo deviceInfo = new DeviceInfo();
        deviceInfo.setId(11L);
        deviceInfo.setDeviceUuid("dev-1");
        when(deviceInfoMapper.selectOne(any())).thenReturn(deviceInfo);

        DeviceConfig deviceConfig = new DeviceConfig();
        deviceConfig.setId(101L);
        deviceConfig.setDeviceId(11L);
        deviceConfig.setNativeRolloutId("rollout-1");
        deviceConfig.setNativeConfigVersion(4L);
        deviceConfig.setNativeApplyStatus(OpenClawNativeApplyStatusEnum.WRITING.name());
        deviceConfig.setNativeLastCommandId("cmd-stage");
        when(deviceConfigMapper.selectOne(any())).thenReturn(deviceConfig);

        RemoteCmdResultPayload payload = new RemoteCmdResultPayload();
        payload.setCommandId("cmd-stage");
        payload.setStatus("success");
        payload.setExitCode(0);
        payload.setFinishedAt(System.currentTimeMillis());

        service.handleCommandResult("dev-1", payload);

        ArgumentCaptor<DeviceConfig> configCaptor = ArgumentCaptor.forClass(DeviceConfig.class);
        verify(deviceConfigMapper).updateById(configCaptor.capture());
        Assertions.assertEquals(OpenClawNativeApplyStatusEnum.RESTARTING.name(), configCaptor.getValue().getNativeApplyStatus());
        verify(remoteCommandRecordMapper).insert(any());
        verify(remoteCommandDispatchService).dispatch(any(), any(), any(), any());
    }

    @Test
    void shouldRollbackToEnvWhenRequested() {
        AuthContext.setUserId(1L);
        DeviceInfo deviceInfo = new DeviceInfo();
        deviceInfo.setId(11L);
        deviceInfo.setDeviceUuid("dev-1");
        when(deviceService.getBoundDevice("dev-1", 1L)).thenReturn(deviceInfo);

        DeviceConfig deviceConfig = new DeviceConfig();
        deviceConfig.setId(101L);
        deviceConfig.setDeviceId(11L);
        deviceConfig.setDeliveryMode(OpenClawDeliveryModeEnum.OPENCLAW_NATIVE.name());
        deviceConfig.setEffectiveDeliveryMode(OpenClawDeliveryModeEnum.OPENCLAW_NATIVE.name());
        deviceConfig.setNativeApplyStatus(OpenClawNativeApplyStatusEnum.APPLIED.name());
        when(deviceConfigMapper.selectOne(any())).thenReturn(deviceConfig);

        OpenClawNativeStatusResponse response = service.rollbackToEnv("dev-1", "manual rollback");

        Assertions.assertEquals(OpenClawDeliveryModeEnum.ENV_ONLY.name(), response.getDeliveryMode());
        Assertions.assertEquals(OpenClawDeliveryModeEnum.ENV_ONLY.name(), response.getEffectiveDeliveryMode());
        Assertions.assertEquals(OpenClawNativeApplyStatusEnum.ROLLED_BACK.name(), response.getNativeApplyStatus());
        verify(deviceConfigMapper).updateById(any());
    }

    @Test
    void shouldUseStructuredStdoutMessageWhenApplyFails() {
        DeviceInfo deviceInfo = new DeviceInfo();
        deviceInfo.setId(11L);
        deviceInfo.setDeviceUuid("dev-1");
        when(deviceInfoMapper.selectOne(any())).thenReturn(deviceInfo);

        DeviceConfig deviceConfig = new DeviceConfig();
        deviceConfig.setId(101L);
        deviceConfig.setDeviceId(11L);
        deviceConfig.setNativeRolloutId("rollout-1");
        deviceConfig.setNativeConfigVersion(4L);
        deviceConfig.setNativeApplyStatus(OpenClawNativeApplyStatusEnum.RESTARTING.name());
        deviceConfig.setNativeLastRestartCommandId("cmd-apply");
        when(deviceConfigMapper.selectOne(any())).thenReturn(deviceConfig);

        RemoteCmdResultPayload payload = new RemoteCmdResultPayload();
        payload.setCommandId("cmd-apply");
        payload.setStatus("failed");
        payload.setExitCode(13);
        payload.setFinishedAt(System.currentTimeMillis());
        payload.setStdout("{\"success\":false,\"stage\":\"restart\",\"message\":\"gateway restart failed\",\"backupPath\":\"/tmp/openclaw.json.bak\"}");

        service.handleCommandResult("dev-1", payload);

        ArgumentCaptor<DeviceConfig> configCaptor = ArgumentCaptor.forClass(DeviceConfig.class);
        verify(deviceConfigMapper).updateById(configCaptor.capture());
        Assertions.assertEquals(OpenClawNativeApplyStatusEnum.ROLLED_BACK.name(), configCaptor.getValue().getNativeApplyStatus());
        Assertions.assertEquals("gateway restart failed | stage=restart | backupPath=/tmp/openclaw.json.bak",
                configCaptor.getValue().getNativeApplyMessage());
    }
}
