package com.ghq.backend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 媒体资产。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("media_asset")
public class MediaAsset extends BaseEntity {

    @TableField("media_id")
    private String mediaId;

    @TableField("device_uuid")
    private String deviceUuid;

    @TableField("owner_user_id")
    private Long ownerUserId;

    @TableField("session_id")
    private String sessionId;

    @TableField("msg_id")
    private String msgId;

    @TableField("media_type")
    private String mediaType;

    @TableField("mime_type")
    private String mimeType;

    @TableField("file_size")
    private Long fileSize;

    @TableField("storage_provider")
    private String storageProvider;

    private String bucket;

    @TableField("object_key")
    private String objectKey;

    @TableField("preview_url")
    private String previewUrl;

    @TableField("thumbnail_url")
    private String thumbnailUrl;

    private String sha256;

    private Integer width;

    private Integer height;

    @TableField("duration_ms")
    private Long durationMs;

    private String status;

    @TableField("error_code")
    private String errorCode;

    @TableField("error_message")
    private String errorMessage;
}
