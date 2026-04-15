package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

/**
 * 远程命令响应。
 */
@Data
@Builder
public class RemoteCommandResponse {

    private String commandId;
    private String status;
    private String message;
}
