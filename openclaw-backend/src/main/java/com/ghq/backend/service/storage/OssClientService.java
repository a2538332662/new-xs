package com.ghq.backend.service.storage;

import com.ghq.backend.config.MediaProperties;
import com.ghq.backend.exception.BusinessException;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.http.HttpMethodName;
import com.qcloud.cos.region.Region;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.PreDestroy;
import java.io.InputStream;
import java.net.URL;
import java.util.Collections;
import java.util.Date;

/**
 * 对象存储客户端服务。
 */
@Slf4j
@Service
public class OssClientService {

    private final MediaProperties mediaProperties;
    private COSClient cosClient;

    public OssClientService(MediaProperties mediaProperties) {
        this.mediaProperties = mediaProperties;
    }

    /**
     * 生成 PUT 预签名 URL。
     *
     * @param objectKey 对象键
     * @return 预签名 URL
     */
    public String generatePresignedPutUrl(String objectKey) {
        COSClient client = ensureClient();
        Date expiration = new Date(System.currentTimeMillis() + mediaProperties.getUploadExpireSeconds() * 1000L);
        URL signedUrl = client.generatePresignedUrl(
                mediaProperties.getBucket(),
                objectKey,
                expiration,
                HttpMethodName.PUT,
                Collections.emptyMap(),
                Collections.emptyMap());
        return signedUrl.toString();
    }

    /**
     * 构建公有访问地址。
     *
     * @param objectKey 对象键
     * @return 预览地址
     */
    public String buildPublicUrl(String objectKey) {
        if (!StringUtils.hasText(mediaProperties.getPublicBaseUrl())) {
            throw new BusinessException(500, "媒体公网域名未配置", "MEDIA_PUBLIC_BASE_URL_MISSING");
        }
        String base = mediaProperties.getPublicBaseUrl().trim();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/" + objectKey;
    }

    /**
     * 通过后端代理将文件写入对象存储。
     *
     * @param objectKey    对象键
     * @param inputStream  文件流
     * @param contentLength 文件大小
     * @param contentType  MIME 类型
     */
    public void upload(String objectKey, InputStream inputStream, long contentLength, String contentType) {
        try {
            com.qcloud.cos.model.ObjectMetadata metadata = new com.qcloud.cos.model.ObjectMetadata();
            metadata.setContentLength(contentLength);
            if (StringUtils.hasText(contentType)) {
                metadata.setContentType(contentType);
            }
            ensureClient().putObject(mediaProperties.getBucket(), objectKey, inputStream, metadata);
        } catch (Exception exception) {
            throw new BusinessException(500, "上传媒体文件失败", "MEDIA_UPLOAD_PROXY_FAILED");
        }
    }

    private COSClient ensureClient() {
        if (cosClient != null) {
            return cosClient;
        }
        synchronized (this) {
            if (cosClient != null) {
                return cosClient;
            }
            if (!StringUtils.hasText(mediaProperties.getSecretId())
                    || !StringUtils.hasText(mediaProperties.getSecretKey())
                    || !StringUtils.hasText(mediaProperties.getRegion())
                    || !StringUtils.hasText(mediaProperties.getBucket())) {
                throw new BusinessException(500, "对象存储配置不完整", "OSS_CONFIG_INVALID");
            }
            COSCredentials cred = new BasicCOSCredentials(mediaProperties.getSecretId(), mediaProperties.getSecretKey());
            ClientConfig clientConfig = new ClientConfig(new Region(mediaProperties.getRegion()));
            cosClient = new COSClient(cred, clientConfig);
            log.info("oss client initialized, region={}, bucket={}", mediaProperties.getRegion(), mediaProperties.getBucket());
            return cosClient;
        }
    }

    /**
     * 关闭客户端。
     */
    @PreDestroy
    public void shutdown() {
        if (cosClient != null) {
            cosClient.shutdown();
        }
    }
}
