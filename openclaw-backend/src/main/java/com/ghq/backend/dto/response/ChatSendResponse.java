package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

/**
 * 聊天发送响应。
 */
@Data
@Builder
public class ChatSendResponse {

    private String msgId;
    private String sessionId;
    private String deviceUuid;
}
