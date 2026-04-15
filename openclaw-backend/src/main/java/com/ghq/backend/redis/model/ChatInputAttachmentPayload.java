package com.ghq.backend.redis.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 聊天输入附件载荷。
 */
@Data
public class ChatInputAttachmentPayload {

    @JsonProperty("media_id")
    private String mediaId;

    @JsonProperty("media_type")
    private String mediaType;

    @JsonProperty("preview_url")
    private String previewUrl;

    private String role;
}
