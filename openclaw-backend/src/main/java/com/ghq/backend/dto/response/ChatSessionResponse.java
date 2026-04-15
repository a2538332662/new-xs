package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

/**
 * 设备聊天主会话响应。
 */
@Data
@Builder
public class ChatSessionResponse {

    private String deviceUuid;
    private String sessionId;
    private String sessionStatus;
    private Boolean created;
}
