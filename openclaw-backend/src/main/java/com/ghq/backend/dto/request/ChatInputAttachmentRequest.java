package com.ghq.backend.dto.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

/**
 * 聊天输入附件请求。
 */
@Data
public class ChatInputAttachmentRequest {

    @JsonAlias({ "media_id" })
    private String mediaId;

    private String mediaType;

    @JsonAlias({ "preview_url" })
    private String previewUrl;

    private String role;
}
