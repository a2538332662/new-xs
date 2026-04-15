package com.ghq.backend.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "backend.jwt")
public class JwtProperties {

    private String secret = "replace-this-jwt-secret-please";
    private Long expireSeconds = 604800L;
}
