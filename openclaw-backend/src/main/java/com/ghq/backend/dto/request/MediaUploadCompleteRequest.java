package com.ghq.backend.dto.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 媒体上传完成请求。
 */
@Data
public class MediaUploadCompleteRequest {

    @NotBlank(message = "mediaId不能为空")
    private String mediaId;

    private String etag;

    private String mimeType;

    private Long fileSize;

    private Integer width;

    private Integer height;

    private Long durationMs;

    private String errorCode;

    private String errorMessage;
}
