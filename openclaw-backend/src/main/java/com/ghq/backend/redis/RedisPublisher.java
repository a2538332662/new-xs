package com.ghq.backend.redis;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ghq.backend.config.RedisTopicsProperties;
import com.ghq.backend.exception.BusinessException;
import com.ghq.backend.redis.model.ChatInputAttachmentPayload;
import com.ghq.backend.redis.model.ChatMessagePayload;
import com.ghq.backend.redis.model.RemoteCmdPayload;
import com.ghq.backend.redis.model.RedisDownlinkMessage;
import com.ghq.backend.redis.model.SysConfigPayload;
import com.ghq.backend.redis.model.WsEnvelope;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Redis 消息发布器。
 */
@Slf4j
@Component
public class RedisPublisher {

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final RedisTopicsProperties topicsProperties;

    public RedisPublisher(StringRedisTemplate stringRedisTemplate,
                          ObjectMapper objectMapper,
                          RedisTopicsProperties topicsProperties) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
        this.topicsProperties = topicsProperties;
    }

    /**
     * 发布配置消息。
     *
     * @param deviceUuid    设备 UUID
     * @param configVersion 配置版本
     * @param config        配置内容
     */
    public void publishSysConfig(String deviceUuid, Long configVersion, Map<String, String> config) {
        SysConfigPayload payload = SysConfigPayload.builder()
                .action("set_env")
                .configVersion(configVersion)
                .config(config)
                .build();
        publishDownlink(deviceUuid, "sys_config", "cfg-" + configVersion + "-" + System.currentTimeMillis(), payload);
    }

    /**
     * 发布聊天消息。
     *
     * @param deviceUuid 设备 UUID
     * @param msgId      消息 ID
     * @param sessionId  会话 ID
     * @param userId     用户 ID
     * @param text       文本
     * @param stream     是否流式
     * @param metadata   元数据
     */
    public void publishChatMessage(String deviceUuid, String msgId, String sessionId,
                                   String userId, String text, boolean stream, Map<String, Object> metadata,
                                   List<ChatInputAttachmentPayload> inputAttachments) {
        ChatMessagePayload payload = ChatMessagePayload.builder()
                .sessionId(sessionId)
                .userId(userId)
                .role("user")
                .text(text)
                .stream(stream)
                .metadata(metadata)
                .inputAttachments(inputAttachments)
                .build();
        publishDownlink(deviceUuid, "chat_msg", msgId, payload);
    }

    /**
     * 发布远程命令。
     *
     * @param deviceUuid 设备 UUID
     * @param commandId  命令 ID
     * @param command    命令
     * @param timeoutSec 超时时间（秒）
     * @param operator   操作人
     * @param reason     执行原因
     */
    public void publishRemoteCmd(String deviceUuid, String commandId, String command, List<String> args,
                                 Integer timeoutSec, String workDir, String operator, String reason) {
        RemoteCmdPayload payload = RemoteCmdPayload.builder()
                .commandId(commandId)
                .command(command)
                .args(args)
                .timeoutSec(timeoutSec)
                .workDir(workDir)
                .operator(operator)
                .reason(reason)
                .build();
        publishDownlink(deviceUuid, "remote_cmd", commandId, payload);
    }

    /**
     * 发布下行消息。
     *
     * @param deviceUuid 设备 UUID
     * @param type       消息类型
     * @param msgId      消息 ID
     * @param payload    载荷
     */
    public void publishDownlink(String deviceUuid, String type, String msgId, Object payload) {
        WsEnvelope<Object> envelope = new WsEnvelope<>();
        envelope.setMsgId(msgId);
        envelope.setType(type);
        envelope.setTimestamp(System.currentTimeMillis());
        envelope.setPayload(payload);

        RedisDownlinkMessage message = new RedisDownlinkMessage();
        message.setDeviceId(deviceUuid);
        message.setMsg(envelope);
        try {
            String json = objectMapper.writeValueAsString(message);
            stringRedisTemplate.convertAndSend(topicsProperties.getDownlink(), json);
            log.info("publish downlink success, topic={}, deviceUuid={}, type={}, msgId={}",
                    topicsProperties.getDownlink(), deviceUuid, type, msgId);
        } catch (JsonProcessingException exception) {
            throw new BusinessException(500, "下行消息序列化失败");
        }
    }
}
