package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

/**
 * 媒体预览地址响应。
 */
@Data
@Builder
public class MediaPreviewUrlResponse {

    private String mediaId;

    private String previewUrl;
}
