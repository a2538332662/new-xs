package com.ghq.backend.service;

import com.ghq.backend.context.AuthContext;
import com.ghq.backend.dto.request.ChatInputAttachmentRequest;
import com.ghq.backend.dto.request.ChatSendRequest;
import com.ghq.backend.dto.response.ChatSessionResponse;
import com.ghq.backend.dto.response.ChatSendResponse;
import com.ghq.backend.entity.DeviceChatSession;
import com.ghq.backend.entity.DeviceInfo;
import com.ghq.backend.redis.RedisPublisher;
import com.ghq.backend.redis.model.ChatInputAttachmentPayload;
import com.ghq.backend.redis.model.ChatReplyPayload;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 聊天服务。
 */
@Slf4j
@Service
public class ChatService {

    private final DeviceService deviceService;
    private final AccountCapabilityService accountCapabilityService;
    private final RedisPublisher redisPublisher;
    private final ChatSessionRegistry chatSessionRegistry;
    private final DeviceChatSessionService deviceChatSessionService;
    private final MediaService mediaService;

    public ChatService(DeviceService deviceService,
                       AccountCapabilityService accountCapabilityService,
                       RedisPublisher redisPublisher,
                       ChatSessionRegistry chatSessionRegistry,
                       DeviceChatSessionService deviceChatSessionService,
                       MediaService mediaService) {
        this.deviceService = deviceService;
        this.accountCapabilityService = accountCapabilityService;
        this.redisPublisher = redisPublisher;
        this.chatSessionRegistry = chatSessionRegistry;
        this.deviceChatSessionService = deviceChatSessionService;
        this.mediaService = mediaService;
    }

    /**
     * 发送聊天消息。
     *
     * @param request 请求
     * @return 响应
     */
    public ChatSendResponse send(ChatSendRequest request) {
        Long userId = AuthContext.getUserId();
        accountCapabilityService.ensureCurrentUserChatEnabled();
        DeviceInfo deviceInfo = deviceService.getBoundDevice(request.getDeviceUuid(), userId);
        String msgId = UUID.randomUUID().toString();
        DeviceChatSessionService.SessionResolveResult sessionResolveResult =
                deviceChatSessionService.getOrCreateActiveSession(deviceInfo.getDeviceUuid(), userId);
        DeviceChatSession session = sessionResolveResult.getSession();
        String resolvedSessionId = session.getSessionId();
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("source", "backend");
        metadata.put("user_id", String.valueOf(userId));
        if (request.getSessionId() != null && !request.getSessionId().trim().isEmpty()
                && !request.getSessionId().equals(resolvedSessionId)) {
            log.warn("client session id ignored, userId={}, deviceUuid={}, requestedSessionId={}, resolvedSessionId={}",
                    userId, request.getDeviceUuid(), request.getSessionId(), resolvedSessionId);
        }
        deviceChatSessionService.touchMessageTime(deviceInfo.getDeviceUuid(), resolvedSessionId);
        List<ChatInputAttachmentPayload> inputAttachments =
                buildInputAttachments(deviceInfo.getDeviceUuid(), request.getInputAttachments(), userId);
        redisPublisher.publishChatMessage(deviceInfo.getDeviceUuid(), msgId, resolvedSessionId,
                String.valueOf(userId), request.getText(), Boolean.TRUE.equals(request.getStream()), metadata,
                inputAttachments);
        log.info("publish chat message, userId={}, deviceUuid={}, requestedSessionId={}, resolvedSessionId={}, msgId={}",
                userId, request.getDeviceUuid(), request.getSessionId(), resolvedSessionId, msgId);
        return ChatSendResponse.builder()
                .msgId(msgId)
                .sessionId(resolvedSessionId)
                .deviceUuid(request.getDeviceUuid())
                .build();
    }

    /**
     * 获取或创建设备主会话。
     *
     * @param deviceUuid 设备 UUID
     * @return 主会话响应
     */
    public ChatSessionResponse getOrCreateSession(String deviceUuid) {
        deviceService.getBoundDevice(deviceUuid, AuthContext.getUserId());
        DeviceChatSessionService.SessionResolveResult result =
                deviceChatSessionService.getOrCreateActiveSession(deviceUuid, AuthContext.getUserId());
        return ChatSessionResponse.builder()
                .deviceUuid(deviceUuid)
                .sessionId(result.getSession().getSessionId())
                .sessionStatus(result.getSession().getSessionStatus())
                .created(result.isCreated())
                .build();
    }

    /**
     * 建立 SSE 通道。
     *
     * @param deviceUuid 设备 UUID
     * @param sessionId  会话 ID
     * @return emitter
     */
    public SseEmitter stream(String deviceUuid, String sessionId) {
        deviceService.getBoundDevice(deviceUuid, AuthContext.getUserId());
        deviceChatSessionService.validateSession(deviceUuid, sessionId, AuthContext.getUserId());
        SseEmitter emitter = new SseEmitter(30L * 60L * 1000L);
        String key = chatSessionRegistry.buildKey(deviceUuid, AuthContext.getUserId(), sessionId);
        chatSessionRegistry.register(deviceUuid, key, emitter);
        chatSessionRegistry.send(key, "connected", "connected");
        return emitter;
    }

    /**
     * 转发聊天回复到 SSE。
     *
     * @param deviceUuid 设备 UUID
     * @param payload    回复载荷
     */
    public void forwardReply(String deviceUuid, ChatReplyPayload payload) {
        if (payload == null || payload.getSessionId() == null || payload.getSessionId().trim().isEmpty()) {
            log.error("drop chat reply because sessionId is blank, deviceUuid={}", deviceUuid);
            return;
        }
        DeviceChatSession session = deviceChatSessionService.findByDeviceUuidAndSessionId(deviceUuid, payload.getSessionId());
        if (session == null) {
            log.error("drop chat reply because session mapping is missing, deviceUuid={}, sessionId={}",
                    deviceUuid, payload.getSessionId());
            return;
        }
        String key = chatSessionRegistry.buildKey(deviceUuid, session.getOwnerUserId(), payload.getSessionId());
        chatSessionRegistry.send(key, "chat_reply", payload);
        deviceChatSessionService.touchReplyTime(deviceUuid, payload.getSessionId());
        if (Boolean.TRUE.equals(payload.getIsEnd())) {
            Map<String, Object> donePayload = new HashMap<>();
            donePayload.put("request_msg_id", payload.getRequestMsgId());
            donePayload.put("msg_id", payload.getMsgId());
            donePayload.put("run_id", payload.getRunId());
            donePayload.put("session_id", payload.getSessionId());
            donePayload.put("finish_reason", payload.getFinishReason());
            chatSessionRegistry.send(key, "done", donePayload);
        }
    }

    /**
     * 设备下线时推送 SSE 提示。
     *
     * @param deviceUuid 设备 UUID
     */
    public void notifyOffline(String deviceUuid) {
        for (String key : chatSessionRegistry.getKeysByDeviceUuid(deviceUuid)) {
            chatSessionRegistry.send(key, "device_offline", "设备离线，请检查设备网络");
        }
        log.info("device offline event received, deviceUuid={}", deviceUuid);
    }

    private List<ChatInputAttachmentPayload> buildInputAttachments(String deviceUuid,
                                                                   List<ChatInputAttachmentRequest> requests,
                                                                   Long userId) {
        if (requests == null || requests.isEmpty()) {
            return null;
        }
        List<ChatInputAttachmentPayload> results = new ArrayList<>();
        for (ChatInputAttachmentRequest request : requests) {
            ChatInputAttachmentPayload payload =
                    mediaService.resolveChatInputAttachment(deviceUuid, request, userId);
            if (payload != null) {
                results.add(payload);
            }
        }
        return results.isEmpty() ? null : results;
    }
}
