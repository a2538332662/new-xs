package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 媒体列表项。
 */
@Data
@Builder
public class MediaItemResponse {

    private String mediaId;

    private String deviceUuid;

    private String sessionId;

    private String msgId;

    private String mediaType;

    private String mimeType;

    private Long fileSize;

    private String previewUrl;

    private String thumbnailUrl;

    private String status;

    private LocalDateTime createTime;
}
