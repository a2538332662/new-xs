package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * 媒体上传初始化响应。
 */
@Data
@Builder
public class MediaUploadInitResponse {

    private String mediaId;

    private String uploadMethod;

    private String uploadUrl;

    private Map<String, String> uploadHeaders;

    private String bucket;

    private String objectKey;

    private Long expireAt;

    private String previewUrl;
}
