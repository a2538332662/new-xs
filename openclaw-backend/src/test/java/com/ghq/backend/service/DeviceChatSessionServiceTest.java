package com.ghq.backend.service;

import com.ghq.backend.entity.DeviceChatSession;
import com.ghq.backend.mapper.DeviceChatSessionMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeviceChatSessionServiceTest {

    @Mock
    private DeviceChatSessionMapper deviceChatSessionMapper;

    @InjectMocks
    private DeviceChatSessionService deviceChatSessionService;

    @Test
    void shouldCreateSessionWhenDeviceHasNoActiveSession() {
        when(deviceChatSessionMapper.selectOne(any())).thenReturn(null);

        DeviceChatSessionService.SessionResolveResult result =
                deviceChatSessionService.getOrCreateActiveSession("dev-1", 101L);

        Assertions.assertTrue(result.isCreated());
        Assertions.assertEquals("dev-1", result.getSession().getDeviceUuid());
        Assertions.assertEquals(101L, result.getSession().getOwnerUserId());
        Assertions.assertNotNull(result.getSession().getSessionId());

        ArgumentCaptor<DeviceChatSession> captor = ArgumentCaptor.forClass(DeviceChatSession.class);
        verify(deviceChatSessionMapper).insert(captor.capture());
        Assertions.assertEquals("ACTIVE", captor.getValue().getSessionStatus());
    }

    @Test
    void shouldReuseExistingSessionAndUpdateOwner() {
        DeviceChatSession existing = new DeviceChatSession();
        existing.setId(1L);
        existing.setDeviceUuid("dev-1");
        existing.setOwnerUserId(100L);
        existing.setSessionId("session-1");
        existing.setSessionStatus("ACTIVE");
        when(deviceChatSessionMapper.selectOne(any())).thenReturn(existing);

        DeviceChatSessionService.SessionResolveResult result =
                deviceChatSessionService.getOrCreateActiveSession("dev-1", 101L);

        Assertions.assertFalse(result.isCreated());
        Assertions.assertEquals("session-1", result.getSession().getSessionId());
        Assertions.assertEquals(101L, result.getSession().getOwnerUserId());
        verify(deviceChatSessionMapper).updateById(existing);
    }
}
