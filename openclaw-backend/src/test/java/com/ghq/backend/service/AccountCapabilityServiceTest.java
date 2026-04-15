package com.ghq.backend.service;

import com.ghq.backend.context.AuthContext;
import com.ghq.backend.dto.request.MockActivateKeyRequest;
import com.ghq.backend.dto.response.AccountCapabilityResponse;
import com.ghq.backend.dto.response.MockActivateKeyResponse;
import com.ghq.backend.entity.AccountCapability;
import com.ghq.backend.entity.DeviceInfo;
import com.ghq.backend.entity.UserDeviceBind;
import com.ghq.backend.enums.AccountCapabilityStatusEnum;
import com.ghq.backend.enums.DeviceStatusEnum;
import com.ghq.backend.mapper.AccountCapabilityMapper;
import com.ghq.backend.mapper.DeviceInfoMapper;
import com.ghq.backend.mapper.UserDeviceBindMapper;
import com.ghq.backend.util.AesCipherUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountCapabilityServiceTest {

    @Mock
    private AccountCapabilityMapper accountCapabilityMapper;
    @Mock
    private UserDeviceBindMapper userDeviceBindMapper;
    @Mock
    private DeviceInfoMapper deviceInfoMapper;
    @Mock
    private DeviceConfigService deviceConfigService;
    @Mock
    private AesCipherUtil aesCipherUtil;

    @InjectMocks
    private AccountCapabilityService accountCapabilityService;

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    @Test
    void shouldReturnNoKeyWhenCapabilityMissing() {
        AuthContext.setUserId(1L);
        when(accountCapabilityMapper.selectOne(any())).thenReturn(null);

        AccountCapabilityResponse response = accountCapabilityService.getCurrentCapability();

        Assertions.assertEquals(AccountCapabilityStatusEnum.NO_KEY.name(), response.getCapabilityStatus());
        Assertions.assertFalse(response.getChatEnabled());
    }

    @Test
    void shouldActivateMockCapabilityAndSyncBoundDevices() {
        AuthContext.setUserId(1L);
        when(accountCapabilityMapper.selectOne(any())).thenReturn(null);
        when(aesCipherUtil.encrypt("sk-test")).thenReturn("enc-sk-test");
        when(aesCipherUtil.encrypt("gateway-token")).thenReturn("enc-gateway-token");
        when(aesCipherUtil.encrypt("provider-key")).thenReturn("enc-provider-key");

        UserDeviceBind bind1 = new UserDeviceBind();
        bind1.setDeviceId(11L);
        UserDeviceBind bind2 = new UserDeviceBind();
        bind2.setDeviceId(12L);
        when(userDeviceBindMapper.selectList(any())).thenReturn(Arrays.asList(bind1, bind2));

        DeviceInfo device1 = new DeviceInfo();
        device1.setId(11L);
        device1.setDeviceUuid("dev-1");
        device1.setStatus(DeviceStatusEnum.ONLINE.name());
        DeviceInfo device2 = new DeviceInfo();
        device2.setId(12L);
        device2.setDeviceUuid("dev-2");
        device2.setStatus(DeviceStatusEnum.OFFLINE.name());
        when(deviceInfoMapper.selectById(11L)).thenReturn(device1);
        when(deviceInfoMapper.selectById(12L)).thenReturn(device2);
        when(deviceConfigService.projectCapabilityToDevice(eq(device1), any(AccountCapability.class), anyBoolean())).thenReturn(true);
        when(deviceConfigService.projectCapabilityToDevice(eq(device2), any(AccountCapability.class), anyBoolean())).thenReturn(false);

        MockActivateKeyRequest request = new MockActivateKeyRequest();
        request.setApiKey("sk-test");
        request.setGatewayToken("gateway-token");
        request.setLlmModel("gpt-4.1-mini");
        request.setImageModel("openai/gpt-4.1-mini");
        request.setImageGenerationModel("minimax/image-01");
        request.setVideoGenerationModel("runway/gen-4");
        request.setProviderApiKey("provider-key");
        request.setProviderApiKeyEnv("CUSTOM_OPENAI_API_KEY");
        request.setProviderBaseUrl("https://gateway.example.com/v1");
        request.setProviderApiType("anthropic-messages");

        MockActivateKeyResponse response = accountCapabilityService.activateMockCapability(request);

        Assertions.assertEquals(AccountCapabilityStatusEnum.KEY_ACTIVE.name(), response.getCapability().getCapabilityStatus());
        Assertions.assertTrue(response.getCapability().getChatEnabled());
        Assertions.assertEquals(2, response.getSyncedDeviceCount());
        Assertions.assertEquals(1, response.getPushedDeviceCount());

        ArgumentCaptor<AccountCapability> capabilityCaptor = ArgumentCaptor.forClass(AccountCapability.class);
        verify(accountCapabilityMapper).insert(capabilityCaptor.capture());
        Assertions.assertEquals(1L, capabilityCaptor.getValue().getUserId());
        Assertions.assertEquals(AccountCapabilityStatusEnum.KEY_ACTIVE.name(), capabilityCaptor.getValue().getCapabilityStatus());
        Assertions.assertEquals(1L, capabilityCaptor.getValue().getConfigVersion());
        Assertions.assertEquals("CUSTOM_OPENAI_API_KEY", capabilityCaptor.getValue().getProviderApiKeyEnv());
        Assertions.assertEquals("https://gateway.example.com/v1", capabilityCaptor.getValue().getProviderBaseUrl());
        Assertions.assertEquals("anthropic-messages", capabilityCaptor.getValue().getProviderApiType());
        Assertions.assertEquals("openai/gpt-4.1-mini", capabilityCaptor.getValue().getImageModel());
        Assertions.assertEquals("minimax/image-01", capabilityCaptor.getValue().getImageGenerationModel());
        Assertions.assertEquals("runway/gen-4", capabilityCaptor.getValue().getVideoGenerationModel());
        verify(deviceConfigService).projectCapabilityToDevice(device1, capabilityCaptor.getValue(), true);
        verify(deviceConfigService).projectCapabilityToDevice(device2, capabilityCaptor.getValue(), true);
    }

    @Test
    void shouldNormalizeBareKimiModelToMoonshotRef() {
        AuthContext.setUserId(1L);
        when(accountCapabilityMapper.selectOne(any())).thenReturn(null);
        when(userDeviceBindMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(aesCipherUtil.encrypt("sk-test")).thenReturn("enc-sk-test");
        when(aesCipherUtil.encrypt("gateway-token")).thenReturn("enc-gateway-token");

        MockActivateKeyRequest request = new MockActivateKeyRequest();
        request.setApiKey("sk-test");
        request.setGatewayToken("gateway-token");
        request.setLlmModel("kimi-k2.5");

        accountCapabilityService.activateMockCapability(request);

        ArgumentCaptor<AccountCapability> capabilityCaptor = ArgumentCaptor.forClass(AccountCapability.class);
        verify(accountCapabilityMapper).insert(capabilityCaptor.capture());
        Assertions.assertEquals("moonshot/kimi-k2.5", capabilityCaptor.getValue().getLlmModel());
    }

    @Test
    void shouldFallbackProviderApiKeyToApiKey() {
        AuthContext.setUserId(1L);
        when(accountCapabilityMapper.selectOne(any())).thenReturn(null);
        when(userDeviceBindMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(aesCipherUtil.encrypt("sk-test")).thenReturn("enc-sk-test");
        when(aesCipherUtil.encrypt("gateway-token")).thenReturn("enc-gateway-token");

        MockActivateKeyRequest request = new MockActivateKeyRequest();
        request.setApiKey("sk-test");
        request.setGatewayToken("gateway-token");
        request.setLlmModel("gpt-4.1-mini");

        accountCapabilityService.activateMockCapability(request);

        ArgumentCaptor<AccountCapability> capabilityCaptor = ArgumentCaptor.forClass(AccountCapability.class);
        verify(accountCapabilityMapper).insert(capabilityCaptor.capture());
        Assertions.assertEquals("enc-sk-test", capabilityCaptor.getValue().getProviderApiKeyCiphertext());
    }
}
