package com.ghq.backend.redis.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 聊天下行载荷。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessagePayload {

    @JsonProperty("session_id")
    private String sessionId;
    @JsonProperty("user_id")
    private String userId;
    private String role;
    private String text;
    private Boolean stream;
    private Map<String, Object> metadata;

    @JsonProperty("input_attachments")
    private List<ChatInputAttachmentPayload> inputAttachments;
}
