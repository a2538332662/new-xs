package com.ghq.backend.controller;

import com.ghq.backend.common.Result;
import com.ghq.backend.dto.request.MediaUploadCompleteRequest;
import com.ghq.backend.dto.request.MediaUploadInitRequest;
import com.ghq.backend.dto.response.MediaItemResponse;
import com.ghq.backend.dto.response.MediaMetaResponse;
import com.ghq.backend.dto.response.MediaPreviewUrlResponse;
import com.ghq.backend.dto.response.MediaUploadCompleteResponse;
import com.ghq.backend.dto.response.MediaUploadInitResponse;
import com.ghq.backend.service.MediaService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 媒体查询接口。
 */
@RestController
@RequestMapping("/api/media")
public class MediaController {

    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @PostMapping("/upload-init")
    public Result<MediaUploadInitResponse> uploadInit(@Validated @RequestBody MediaUploadInitRequest request) {
        return Result.success(mediaService.initUserUpload(request));
    }

    @PostMapping("/upload-complete")
    public Result<MediaUploadCompleteResponse> uploadComplete(@Validated @RequestBody MediaUploadCompleteRequest request) {
        return Result.success(mediaService.completeUserUpload(request));
    }

    @PostMapping("/upload-file")
    public Result<MediaUploadCompleteResponse> uploadFile(@RequestParam String mediaId,
                                                          @RequestParam("file") MultipartFile file) {
        return Result.success(mediaService.uploadUserFile(mediaId, file));
    }

    /**
     * 查询媒体列表。
     *
     * @param deviceUuid 设备 UUID
     * @param cursor     游标
     * @param size       分页大小
     * @return 列表
     */
    @GetMapping("/list")
    public Result<List<MediaItemResponse>> list(@RequestParam String deviceUuid,
                                                @RequestParam(required = false) Long cursor,
                                                @RequestParam(required = false) Integer size) {
        return Result.success(mediaService.list(deviceUuid, cursor, size));
    }

    /**
     * 查询媒体详情。
     *
     * @param mediaId 媒体 ID
     * @return 详情
     */
    @GetMapping("/{mediaId}/meta")
    public Result<MediaMetaResponse> meta(@PathVariable String mediaId) {
        return Result.success(mediaService.meta(mediaId));
    }

    /**
     * 获取媒体预览地址。
     *
     * @param mediaId 媒体 ID
     * @return 预览地址
     */
    @GetMapping("/{mediaId}/preview-url")
    public Result<MediaPreviewUrlResponse> previewUrl(@PathVariable String mediaId) {
        return Result.success(mediaService.previewUrl(mediaId));
    }
}
