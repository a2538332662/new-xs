package com.ghq.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ghq.backend.entity.DeviceChatSession;
import com.ghq.backend.enums.DeviceChatSessionStatusEnum;
import com.ghq.backend.exception.BusinessException;
import com.ghq.backend.mapper.DeviceChatSessionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 设备聊天主会话服务。
 */
@Slf4j
@Service
public class DeviceChatSessionService {

    private final DeviceChatSessionMapper deviceChatSessionMapper;

    public DeviceChatSessionService(DeviceChatSessionMapper deviceChatSessionMapper) {
        this.deviceChatSessionMapper = deviceChatSessionMapper;
    }

    /**
     * 查询或创建设备主会话。
     *
     * @param deviceUuid 设备 UUID
     * @param userId     当前用户 ID
     * @return 解析结果
     */
    @Transactional(rollbackFor = Exception.class)
    public SessionResolveResult getOrCreateActiveSession(String deviceUuid, Long userId) {
        DeviceChatSession session = findByDeviceUuid(deviceUuid);
        if (session == null) {
            try {
                DeviceChatSession created = new DeviceChatSession();
                created.setDeviceUuid(deviceUuid);
                created.setOwnerUserId(userId);
                created.setSessionId(UUID.randomUUID().toString());
                created.setSessionStatus(DeviceChatSessionStatusEnum.ACTIVE.name());
                created.setSource("BACKEND");
                created.setResetCount(0);
                deviceChatSessionMapper.insert(created);
                log.info("create device chat session, deviceUuid={}, userId={}, sessionId={}",
                        deviceUuid, userId, created.getSessionId());
                return new SessionResolveResult(created, true);
            } catch (DuplicateKeyException exception) {
                log.warn("device chat session created concurrently, deviceUuid={}, userId={}", deviceUuid, userId);
                session = findByDeviceUuid(deviceUuid);
            }
        }
        if (session == null) {
            throw new BusinessException(500, "设备主会话创建失败", "SESSION_CREATE_FAILED");
        }
        if (!userId.equals(session.getOwnerUserId())) {
            session.setOwnerUserId(userId);
            deviceChatSessionMapper.updateById(session);
        }
        return new SessionResolveResult(session, false);
    }

    /**
     * 查询设备当前主会话。
     *
     * @param deviceUuid 设备 UUID
     * @return 主会话
     */
    public DeviceChatSession getActiveSession(String deviceUuid) {
        DeviceChatSession session = findByDeviceUuid(deviceUuid);
        if (session == null) {
            throw new BusinessException(404, "设备主会话不存在", "SESSION_NOT_FOUND");
        }
        return session;
    }

    /**
     * 校验设备主会话是否匹配。
     *
     * @param deviceUuid 设备 UUID
     * @param sessionId  会话 ID
     * @param userId     当前用户 ID
     * @return 主会话
     */
    public DeviceChatSession validateSession(String deviceUuid, String sessionId, Long userId) {
        DeviceChatSession session = getActiveSession(deviceUuid);
        if (!session.getSessionId().equals(sessionId)) {
            throw new BusinessException(409, "当前设备会话已更新，请重新进入聊天页", "SESSION_MISMATCH");
        }
        if (!userId.equals(session.getOwnerUserId())) {
            throw new BusinessException(403, "当前用户不是设备主会话持有者", "SESSION_OWNER_MISMATCH");
        }
        return session;
    }

    /**
     * 按设备和会话查询。
     *
     * @param deviceUuid 设备 UUID
     * @param sessionId  会话 ID
     * @return 主会话
     */
    public DeviceChatSession findByDeviceUuidAndSessionId(String deviceUuid, String sessionId) {
        return deviceChatSessionMapper.selectOne(new LambdaQueryWrapper<DeviceChatSession>()
                .eq(DeviceChatSession::getDeviceUuid, deviceUuid)
                .eq(DeviceChatSession::getSessionId, sessionId)
                .last("limit 1"));
    }

    /**
     * 更新最近发送时间。
     *
     * @param deviceUuid 设备 UUID
     * @param sessionId  会话 ID
     */
    public void touchMessageTime(String deviceUuid, String sessionId) {
        updateTimestamps(deviceUuid, sessionId, true);
    }

    /**
     * 更新最近回复时间。
     *
     * @param deviceUuid 设备 UUID
     * @param sessionId  会话 ID
     */
    public void touchReplyTime(String deviceUuid, String sessionId) {
        updateTimestamps(deviceUuid, sessionId, false);
    }

    private DeviceChatSession findByDeviceUuid(String deviceUuid) {
        return deviceChatSessionMapper.selectOne(new LambdaQueryWrapper<DeviceChatSession>()
                .eq(DeviceChatSession::getDeviceUuid, deviceUuid)
                .last("limit 1"));
    }

    private void updateTimestamps(String deviceUuid, String sessionId, boolean messageTime) {
        DeviceChatSession session = findByDeviceUuidAndSessionId(deviceUuid, sessionId);
        if (session == null) {
            throw new BusinessException(404, "设备主会话不存在", "SESSION_NOT_FOUND");
        }
        if (messageTime) {
            session.setLastMessageTime(LocalDateTime.now());
        } else {
            session.setLastReplyTime(LocalDateTime.now());
        }
        deviceChatSessionMapper.updateById(session);
    }

    /**
     * 会话解析结果。
     */
    public static class SessionResolveResult {
        private final DeviceChatSession session;
        private final boolean created;

        public SessionResolveResult(DeviceChatSession session, boolean created) {
            this.session = session;
            this.created = created;
        }

        public DeviceChatSession getSession() {
            return session;
        }

        public boolean isCreated() {
            return created;
        }
    }
}
