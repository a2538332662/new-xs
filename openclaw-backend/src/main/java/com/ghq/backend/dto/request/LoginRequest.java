package com.ghq.backend.dto.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 登录请求。
 */
@Data
public class LoginRequest {

    @NotBlank(message = "openId不能为空")
    private String openId;

    private String nickname;

    private String avatarUrl;
}
