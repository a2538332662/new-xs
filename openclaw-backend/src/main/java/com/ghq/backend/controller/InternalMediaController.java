package com.ghq.backend.controller;

import com.ghq.backend.common.Result;
import com.ghq.backend.dto.request.MediaUploadCompleteRequest;
import com.ghq.backend.dto.request.MediaUploadInitRequest;
import com.ghq.backend.dto.response.MediaUploadCompleteResponse;
import com.ghq.backend.dto.response.MediaUploadInitResponse;
import com.ghq.backend.service.MediaService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 设备媒体内部接口。
 */
@RestController
@RequestMapping("/internal/media")
public class InternalMediaController {

    private final MediaService mediaService;

    public InternalMediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    /**
     * 初始化上传。
     *
     * @param request 请求
     * @param token   设备上传令牌
     * @return 结果
     */
    @PostMapping("/upload-init")
    public Result<MediaUploadInitResponse> uploadInit(@Validated @RequestBody MediaUploadInitRequest request,
                                                      @RequestHeader(value = "X-Device-Upload-Token", required = false) String token) {
        return Result.success(mediaService.initUpload(request, token));
    }

    /**
     * 完成上传。
     *
     * @param request 请求
     * @param token   设备上传令牌
     * @return 结果
     */
    @PostMapping("/upload-complete")
    public Result<MediaUploadCompleteResponse> uploadComplete(@Validated @RequestBody MediaUploadCompleteRequest request,
                                                              @RequestHeader(value = "X-Device-Upload-Token", required = false) String token) {
        return Result.success(mediaService.completeUpload(request, token));
    }
}
