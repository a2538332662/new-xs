package com.ghq.backend.dto.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.util.List;

/**
 * 聊天发送请求。
 */
@Data
public class ChatSendRequest {

    @NotBlank(message = "deviceUuid不能为空")
    private String deviceUuid;

    @NotBlank(message = "text不能为空")
    private String text;

    private String sessionId;

    private Boolean stream = Boolean.TRUE;

    private List<ChatInputAttachmentRequest> inputAttachments;
}
