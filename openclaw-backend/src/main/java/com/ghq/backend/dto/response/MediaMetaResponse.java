package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 媒体详情。
 */
@Data
@Builder
public class MediaMetaResponse {

    private String mediaId;

    private String deviceUuid;

    private Long ownerUserId;

    private String sessionId;

    private String msgId;

    private String mediaType;

    private String mimeType;

    private Long fileSize;

    private String storageProvider;

    private String bucket;

    private String objectKey;

    private String previewUrl;

    private String thumbnailUrl;

    private String sha256;

    private Integer width;

    private Integer height;

    private Long durationMs;

    private String status;

    private String errorCode;

    private String errorMessage;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
