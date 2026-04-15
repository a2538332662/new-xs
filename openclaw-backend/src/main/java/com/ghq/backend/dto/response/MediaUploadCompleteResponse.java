package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

/**
 * 媒体上传完成响应。
 */
@Data
@Builder
public class MediaUploadCompleteResponse {

    private String mediaId;

    private String previewUrl;

    private String status;
}
