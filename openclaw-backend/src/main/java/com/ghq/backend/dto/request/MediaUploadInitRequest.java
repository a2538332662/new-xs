package com.ghq.backend.dto.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 媒体上传初始化请求。
 */
@Data
public class MediaUploadInitRequest {

    @NotBlank(message = "deviceUuid不能为空")
    private String deviceUuid;

    private String sessionId;

    private String msgId;

    @NotBlank(message = "mediaType不能为空")
    private String mediaType;

    private String originName;

    @NotNull(message = "fileSize不能为空")
    private Long fileSize;

    private String sha256;
}
