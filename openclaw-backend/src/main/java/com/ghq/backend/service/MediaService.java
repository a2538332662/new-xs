package com.ghq.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ghq.backend.config.MediaProperties;
import com.ghq.backend.context.AuthContext;
import com.ghq.backend.dto.request.ChatInputAttachmentRequest;
import com.ghq.backend.dto.request.MediaUploadCompleteRequest;
import com.ghq.backend.dto.request.MediaUploadInitRequest;
import com.ghq.backend.dto.response.MediaItemResponse;
import com.ghq.backend.dto.response.MediaMetaResponse;
import com.ghq.backend.dto.response.MediaPreviewUrlResponse;
import com.ghq.backend.dto.response.MediaUploadCompleteResponse;
import com.ghq.backend.dto.response.MediaUploadInitResponse;
import com.ghq.backend.entity.DeviceChatSession;
import com.ghq.backend.entity.MediaAsset;
import com.ghq.backend.exception.BusinessException;
import com.ghq.backend.mapper.MediaAssetMapper;
import com.ghq.backend.redis.model.ChatInputAttachmentPayload;
import com.ghq.backend.service.storage.OssClientService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 媒体服务。
 */
@Slf4j
@Service
public class MediaService {

    private static final int MAX_PAGE_SIZE = 50;

    private final MediaAssetMapper mediaAssetMapper;
    private final MediaProperties mediaProperties;
    private final OssClientService ossClientService;
    private final DeviceService deviceService;
    private final DeviceOwnershipService deviceOwnershipService;
    private final DeviceChatSessionService deviceChatSessionService;

    public MediaService(MediaAssetMapper mediaAssetMapper,
                        MediaProperties mediaProperties,
                        OssClientService ossClientService,
                        DeviceService deviceService,
                        DeviceOwnershipService deviceOwnershipService,
                        DeviceChatSessionService deviceChatSessionService) {
        this.mediaAssetMapper = mediaAssetMapper;
        this.mediaProperties = mediaProperties;
        this.ossClientService = ossClientService;
        this.deviceService = deviceService;
        this.deviceOwnershipService = deviceOwnershipService;
        this.deviceChatSessionService = deviceChatSessionService;
    }

    /**
     * 初始化媒体上传。
     *
     * @param request 请求
     * @param token   设备令牌
     * @return 响应
     */
    public MediaUploadInitResponse initUpload(MediaUploadInitRequest request, String token) {
        validateDeviceUploadToken(token);
        return initUploadInternal(request, resolveOwnerUserId(request.getDeviceUuid(), request.getSessionId()));
    }

    public MediaUploadInitResponse initUserUpload(MediaUploadInitRequest request) {
        Long userId = AuthContext.getUserId();
        deviceService.getBoundDevice(request.getDeviceUuid(), userId);
        return initUploadInternal(request, userId);
    }

    public MediaUploadCompleteResponse completeUpload(MediaUploadCompleteRequest request, String token) {
        validateDeviceUploadToken(token);
        return completeUploadInternal(request, null);
    }

    public MediaUploadCompleteResponse completeUserUpload(MediaUploadCompleteRequest request) {
        return completeUploadInternal(request, AuthContext.getUserId());
    }

    public MediaUploadCompleteResponse uploadUserFile(String mediaId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "上传文件不能为空", "MEDIA_FILE_REQUIRED");
        }
        MediaAsset mediaAsset = requireMediaOwned(mediaId, AuthContext.getUserId());
        try {
            ossClientService.upload(mediaAsset.getObjectKey(), file.getInputStream(), file.getSize(), file.getContentType());
        } catch (IOException exception) {
            throw new BusinessException(500, "读取上传文件失败", "MEDIA_FILE_READ_FAILED");
        }
        MediaUploadCompleteRequest request = new MediaUploadCompleteRequest();
        request.setMediaId(mediaId);
        request.setMimeType(file.getContentType());
        request.setFileSize(file.getSize());
        return completeUploadInternal(request, AuthContext.getUserId());
    }

    public ChatInputAttachmentPayload resolveChatInputAttachment(String deviceUuid,
                                                                 ChatInputAttachmentRequest request,
                                                                 Long userId) {
        if (request == null) {
            return null;
        }
        if (!StringUtils.hasText(request.getMediaId())) {
            throw new BusinessException(400, "inputAttachments.mediaId不能为空", "CHAT_INPUT_MEDIA_ID_REQUIRED");
        }
        MediaAsset mediaAsset = getByMediaId(request.getMediaId());
        if (!deviceUuid.equals(mediaAsset.getDeviceUuid())) {
            throw new BusinessException(403, "参考媒体不属于当前设备", "CHAT_INPUT_MEDIA_DEVICE_MISMATCH");
        }
        String storedType = mediaAsset.getMediaType();
        if (!"image".equalsIgnoreCase(storedType) && !"video".equalsIgnoreCase(storedType)) {
            throw new BusinessException(400, "当前仅支持图片或视频作为参考媒体", "CHAT_INPUT_MEDIA_TYPE_INVALID");
        }
        if (!"READY".equalsIgnoreCase(mediaAsset.getStatus())) {
            throw new BusinessException(400, "参考媒体尚未上传完成", "CHAT_INPUT_MEDIA_NOT_READY");
        }
        ChatInputAttachmentPayload payload = new ChatInputAttachmentPayload();
        payload.setMediaId(mediaAsset.getMediaId());
        payload.setMediaType(mediaAsset.getMediaType());
        String preview = StringUtils.hasText(mediaAsset.getPreviewUrl())
                ? mediaAsset.getPreviewUrl()
                : request.getPreviewUrl();
        payload.setPreviewUrl(preview);
        payload.setRole(StringUtils.hasText(request.getRole()) ? request.getRole() : "reference");
        return payload;
    }

    private MediaUploadInitResponse initUploadInternal(MediaUploadInitRequest request, Long ownerUserId) {
        String mediaType = normalizeMediaType(request.getMediaType());
        String mediaId = "m_" + UUID.randomUUID().toString().replace("-", "");
        String objectKey = buildObjectKey(request.getDeviceUuid(), mediaId, request.getOriginName());
        String previewUrl = ossClientService.buildPublicUrl(objectKey);
        String uploadUrl = ossClientService.generatePresignedPutUrl(objectKey);

        MediaAsset mediaAsset = new MediaAsset();
        mediaAsset.setMediaId(mediaId);
        mediaAsset.setDeviceUuid(request.getDeviceUuid());
        mediaAsset.setOwnerUserId(ownerUserId);
        mediaAsset.setSessionId(request.getSessionId());
        mediaAsset.setMsgId(request.getMsgId());
        mediaAsset.setMediaType(mediaType);
        mediaAsset.setFileSize(request.getFileSize());
        mediaAsset.setStorageProvider("oss");
        mediaAsset.setBucket(mediaProperties.getBucket());
        mediaAsset.setObjectKey(objectKey);
        mediaAsset.setPreviewUrl(previewUrl);
        mediaAsset.setSha256(request.getSha256());
        mediaAsset.setStatus("INIT");
        mediaAssetMapper.insert(mediaAsset);

        long expireAt = System.currentTimeMillis() + mediaProperties.getUploadExpireSeconds() * 1000L;
        return MediaUploadInitResponse.builder()
                .mediaId(mediaId)
                .uploadMethod("presigned_put")
                .uploadUrl(uploadUrl)
                .uploadHeaders(Collections.emptyMap())
                .bucket(mediaProperties.getBucket())
                .objectKey(objectKey)
                .expireAt(expireAt)
                .previewUrl(previewUrl)
                .build();
    }

    private MediaUploadCompleteResponse completeUploadInternal(MediaUploadCompleteRequest request, Long expectedOwnerUserId) {
        MediaAsset mediaAsset = getByMediaId(request.getMediaId());
        if (expectedOwnerUserId != null && !expectedOwnerUserId.equals(mediaAsset.getOwnerUserId())) {
            throw new BusinessException(403, "无权操作该媒体", "MEDIA_FORBIDDEN");
        }
        LambdaUpdateWrapper<MediaAsset> updateWrapper = new LambdaUpdateWrapper<MediaAsset>()
                .eq(MediaAsset::getMediaId, request.getMediaId())
                .set(MediaAsset::getMimeType, request.getMimeType())
                .set(MediaAsset::getWidth, request.getWidth())
                .set(MediaAsset::getHeight, request.getHeight())
                .set(MediaAsset::getDurationMs, request.getDurationMs());
        if (request.getFileSize() != null && request.getFileSize() > 0) {
            updateWrapper.set(MediaAsset::getFileSize, request.getFileSize());
        }
        if (StringUtils.hasText(request.getErrorCode())) {
            updateWrapper.set(MediaAsset::getStatus, "FAILED")
                    .set(MediaAsset::getErrorCode, request.getErrorCode())
                    .set(MediaAsset::getErrorMessage, request.getErrorMessage());
            mediaAssetMapper.update(null, updateWrapper);
            return MediaUploadCompleteResponse.builder()
                    .mediaId(request.getMediaId())
                    .previewUrl(mediaAsset.getPreviewUrl())
                    .status("FAILED")
                    .build();
        }
        updateWrapper.set(MediaAsset::getStatus, "READY")
                .set(MediaAsset::getErrorCode, null)
                .set(MediaAsset::getErrorMessage, null);
        mediaAssetMapper.update(null, updateWrapper);
        return MediaUploadCompleteResponse.builder()
                .mediaId(request.getMediaId())
                .previewUrl(mediaAsset.getPreviewUrl())
                .status("READY")
                .build();
    }

    /**
     * 查询媒体列表。
     *
     * @param deviceUuid 设备 UUID
     * @param cursor     游标
     * @param size       数量
     * @return 列表
     */
    public List<MediaItemResponse> list(String deviceUuid, Long cursor, Integer size) {
        Long userId = AuthContext.getUserId();
        deviceService.getBoundDevice(deviceUuid, userId);
        int limit = size == null || size <= 0 ? 20 : Math.min(size, MAX_PAGE_SIZE);
        LambdaQueryWrapper<MediaAsset> wrapper = new LambdaQueryWrapper<MediaAsset>()
                .eq(MediaAsset::getDeviceUuid, deviceUuid)
                .eq(MediaAsset::getOwnerUserId, userId)
                .orderByDesc(MediaAsset::getId)
                .last("limit " + limit);
        if (cursor != null && cursor > 0) {
            wrapper.lt(MediaAsset::getId, cursor);
        }
        return mediaAssetMapper.selectList(wrapper).stream()
                .map(this::toItemResponse)
                .collect(Collectors.toList());
    }

    /**
     * 查询媒体详情。
     *
     * @param mediaId 媒体 ID
     * @return 详情
     */
    public MediaMetaResponse meta(String mediaId) {
        MediaAsset mediaAsset = requireMediaOwned(mediaId, AuthContext.getUserId());
        return toMetaResponse(mediaAsset);
    }

    /**
     * 获取媒体预览地址。
     *
     * @param mediaId 媒体 ID
     * @return 预览地址
     */
    public MediaPreviewUrlResponse previewUrl(String mediaId) {
        MediaAsset mediaAsset = requireMediaOwned(mediaId, AuthContext.getUserId());
        return MediaPreviewUrlResponse.builder()
                .mediaId(mediaId)
                .previewUrl(mediaAsset.getPreviewUrl())
                .build();
    }

    private void validateDeviceUploadToken(String token) {
        String expected = mediaProperties.getDeviceUploadToken();
        if (!StringUtils.hasText(expected)) {
            log.warn("media device upload token is empty, upload-init/complete currently not protected");
            return;
        }
        if (!expected.equals(token)) {
            throw new BusinessException(401, "设备上传鉴权失败", "MEDIA_DEVICE_AUTH_FAILED");
        }
    }

    private String normalizeMediaType(String mediaType) {
        String value = mediaType == null ? "" : mediaType.trim().toLowerCase();
        if (!"image".equals(value) && !"video".equals(value)) {
            throw new BusinessException(400, "mediaType仅支持image/video", "MEDIA_TYPE_INVALID");
        }
        return value;
    }

    private Long resolveOwnerUserId(String deviceUuid, String sessionId) {
        if (StringUtils.hasText(sessionId)) {
            DeviceChatSession session = deviceChatSessionService.findByDeviceUuidAndSessionId(deviceUuid, sessionId);
            if (session != null) {
                return session.getOwnerUserId();
            }
        }
        return deviceOwnershipService.findAnyBoundUserId(deviceUuid);
    }

    private String buildObjectKey(String deviceUuid, String mediaId, String originName) {
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String ext = "";
        if (StringUtils.hasText(originName)) {
            int index = originName.lastIndexOf('.');
            if (index >= 0 && index < originName.length() - 1) {
                ext = originName.substring(index).toLowerCase();
            }
        }
        return month + "/" + deviceUuid + "/" + mediaId + ext;
    }

    private MediaAsset getByMediaId(String mediaId) {
        MediaAsset mediaAsset = mediaAssetMapper.selectOne(new LambdaQueryWrapper<MediaAsset>()
                .eq(MediaAsset::getMediaId, mediaId)
                .last("limit 1"));
        if (mediaAsset == null) {
            throw new BusinessException(404, "媒体不存在", "MEDIA_NOT_FOUND");
        }
        return mediaAsset;
    }

    private MediaAsset requireMediaOwned(String mediaId, Long userId) {
        MediaAsset mediaAsset = getByMediaId(mediaId);
        if (!userId.equals(mediaAsset.getOwnerUserId())) {
            throw new BusinessException(403, "无权访问该媒体", "MEDIA_FORBIDDEN");
        }
        return mediaAsset;
    }

    private MediaItemResponse toItemResponse(MediaAsset mediaAsset) {
        return MediaItemResponse.builder()
                .mediaId(mediaAsset.getMediaId())
                .deviceUuid(mediaAsset.getDeviceUuid())
                .sessionId(mediaAsset.getSessionId())
                .msgId(mediaAsset.getMsgId())
                .mediaType(mediaAsset.getMediaType())
                .mimeType(mediaAsset.getMimeType())
                .fileSize(mediaAsset.getFileSize())
                .previewUrl(mediaAsset.getPreviewUrl())
                .thumbnailUrl(mediaAsset.getThumbnailUrl())
                .status(mediaAsset.getStatus())
                .createTime(mediaAsset.getCreateTime())
                .build();
    }

    private MediaMetaResponse toMetaResponse(MediaAsset mediaAsset) {
        return MediaMetaResponse.builder()
                .mediaId(mediaAsset.getMediaId())
                .deviceUuid(mediaAsset.getDeviceUuid())
                .ownerUserId(mediaAsset.getOwnerUserId())
                .sessionId(mediaAsset.getSessionId())
                .msgId(mediaAsset.getMsgId())
                .mediaType(mediaAsset.getMediaType())
                .mimeType(mediaAsset.getMimeType())
                .fileSize(mediaAsset.getFileSize())
                .storageProvider(mediaAsset.getStorageProvider())
                .bucket(mediaAsset.getBucket())
                .objectKey(mediaAsset.getObjectKey())
                .previewUrl(mediaAsset.getPreviewUrl())
                .thumbnailUrl(mediaAsset.getThumbnailUrl())
                .sha256(mediaAsset.getSha256())
                .width(mediaAsset.getWidth())
                .height(mediaAsset.getHeight())
                .durationMs(mediaAsset.getDurationMs())
                .status(mediaAsset.getStatus())
                .errorCode(mediaAsset.getErrorCode())
                .errorMessage(mediaAsset.getErrorMessage())
                .createTime(mediaAsset.getCreateTime())
                .updateTime(mediaAsset.getUpdateTime())
                .build();
    }
}
