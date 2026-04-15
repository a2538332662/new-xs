package com.clashcube.api.auth;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MeResponse(
    @JsonProperty("userId") long userId,
    @JsonProperty("openId") String openId,
    String nickname,
    @JsonProperty("avatarUrl") String avatarUrl,
    String email
) {}
