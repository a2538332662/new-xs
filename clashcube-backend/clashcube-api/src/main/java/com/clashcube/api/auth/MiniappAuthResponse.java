package com.clashcube.api.auth;

import com.fasterxml.jackson.annotation.JsonProperty;

/** 小程序登录响应（扁平 JSON，与 uni-app request 解析一致） */
public record MiniappAuthResponse(
    String token,
    @JsonProperty("userId") long userId,
    @JsonProperty("openId") String openId,
    String nickname,
    @JsonProperty("avatarUrl") String avatarUrl
) {}
