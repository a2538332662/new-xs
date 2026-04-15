package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

/**
 * 登录响应。
 */
@Data
@Builder
public class LoginResponse {

    private String token;
    private Long userId;
    private String openId;
    private String nickname;
    private String avatarUrl;
}
