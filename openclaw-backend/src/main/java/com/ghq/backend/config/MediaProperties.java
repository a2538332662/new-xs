package com.ghq.backend.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 媒体配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "backend.media")
public class MediaProperties {

    /**
     * 对象存储公有访问域名（例如 https://bucket-xxx.cos.ap-shanghai.myqcloud.com）。
     */
    private String publicBaseUrl;

    /**
     * 对象存储桶名称。
     */
    private String bucket;

    /**
     * 对象存储区域。
     */
    private String region;

    /**
     * SecretId。
     */
    private String secretId;

    /**
     * SecretKey。
     */
    private String secretKey;

    /**
     * 设备上传鉴权令牌；为空时不校验（仅开发环境建议）。
     */
    private String deviceUploadToken;

    /**
     * 预签名上传 URL 有效期秒数。
     */
    private Integer uploadExpireSeconds = 900;
}
