package com.ghq.backend.dto.response;

import lombok.Builder;
import lombok.Data;

/**
 * 用户资料响应。
 */
@Data
@Builder
public class UserProfileResponse {

    private Long userId;
    private String openId;
    private String nickname;
    private String avatarUrl;
}
