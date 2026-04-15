package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 批量远程命令响应。
 */
@Data
@Builder
public class RemoteCommandBatchResponse {

    private String batchId;
    private Integer totalCount;
    private List<RemoteCommandBatchItemResponse> items;
}
