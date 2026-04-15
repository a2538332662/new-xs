package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

/**
 * 批量远程命令子项响应。
 */
@Data
@Builder
public class RemoteCommandBatchItemResponse {

    private String deviceUuid;
    private String commandId;
    private String status;
}
