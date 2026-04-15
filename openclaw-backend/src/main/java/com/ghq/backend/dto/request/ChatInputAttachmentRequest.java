package com.ghq.backend.dto.request;

import lombok.Data;

/**
 * 聊天输入附件请求。
 */
@Data
public class ChatInputAttachmentRequest {

    private String mediaId;

    private String mediaType;

    private String previewUrl;

    private String role;
}
