package com.ghq.backend.redis;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ghq.backend.config.RedisTopicsProperties;
import com.ghq.backend.redis.model.ChatReplyPayload;
import com.ghq.backend.redis.model.DeviceStatusEvent;
import com.ghq.backend.redis.model.RemoteCmdResultPayload;
import com.ghq.backend.redis.model.RedisUplinkMessage;
import com.ghq.backend.redis.model.SysConfigAckPayload;
import com.ghq.backend.service.ChatService;
import com.ghq.backend.service.DeviceConfigService;
import com.ghq.backend.service.RemoteCommandService;
import com.ghq.backend.service.DeviceStatusService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

/**
 * Redis 入站监听器。
 */
@Slf4j
@Component
public class RedisInboundMessageListener implements MessageListener {

    private final ObjectMapper objectMapper;
    private final RedisTopicsProperties topicsProperties;
    private final DeviceStatusService deviceStatusService;
    private final DeviceConfigService deviceConfigService;
    private final ChatService chatService;
    private final RemoteCommandService remoteCommandService;

    public RedisInboundMessageListener(ObjectMapper objectMapper,
                                       RedisTopicsProperties topicsProperties,
                                       DeviceStatusService deviceStatusService,
                                       DeviceConfigService deviceConfigService,
                                       ChatService chatService,
                                       RemoteCommandService remoteCommandService) {
        this.objectMapper = objectMapper;
        this.topicsProperties = topicsProperties;
        this.deviceStatusService = deviceStatusService;
        this.deviceConfigService = deviceConfigService;
        this.chatService = chatService;
        this.remoteCommandService = remoteCommandService;
    }

    /**
     * 处理 Redis 消息。
     *
     * @param message 消息体
     * @param pattern pattern
     */
    @Override
    public void onMessage(Message message, byte[] pattern) {
        String channel = new String(message.getChannel());
        String body = new String(message.getBody());
        try {
            if (topicsProperties.getStatusEvent().equals(channel)) {
                DeviceStatusEvent event = objectMapper.readValue(body, DeviceStatusEvent.class);
                deviceStatusService.handleStatusEvent(event);
                return;
            }
            if (topicsProperties.getUplink().equals(channel)) {
                handleUplink(body);
            }
        } catch (Exception exception) {
            log.error("handle redis message failed, channel={}, body={}", channel, body, exception);
        }
    }

    private void handleUplink(String body) throws Exception {
        RedisUplinkMessage uplinkMessage = objectMapper.readValue(body, RedisUplinkMessage.class);
        if (uplinkMessage.getMsg() == null) {
            return;
        }
        String type = uplinkMessage.getMsg().getType();
        JsonNode payloadNode = objectMapper.valueToTree(uplinkMessage.getMsg().getPayload());
        if ("sys_config_ack".equals(type)) {
            deviceConfigService.handleConfigAck(uplinkMessage.getDeviceId(),
                    objectMapper.treeToValue(payloadNode, SysConfigAckPayload.class));
        } else if ("chat_reply".equals(type)) {
            ChatReplyPayload payload = objectMapper.treeToValue(payloadNode, ChatReplyPayload.class);
            if (uplinkMessage.getMsg() != null) {
                payload.setMsgId(uplinkMessage.getMsg().getMsgId());
                if (payload.getRequestMsgId() == null || payload.getRequestMsgId().trim().isEmpty()) {
                    payload.setRequestMsgId(uplinkMessage.getMsg().getMsgId());
                }
            }
            chatService.forwardReply(uplinkMessage.getDeviceId(), payload);
        } else if ("remote_cmd_result".equals(type)) {
            remoteCommandService.handleResult(uplinkMessage.getDeviceId(),
                    objectMapper.treeToValue(payloadNode, RemoteCmdResultPayload.class));
        }
    }
}
