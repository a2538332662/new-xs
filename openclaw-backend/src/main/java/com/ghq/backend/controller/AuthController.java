package com.ghq.backend.controller;

import com.ghq.backend.common.Result;
import com.ghq.backend.dto.request.LoginRequest;
import com.ghq.backend.dto.response.LoginResponse;
import com.ghq.backend.dto.response.UserProfileResponse;
import com.ghq.backend.service.AuthService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * 登录。
     *
     * @param request 登录请求
     * @return 登录结果
     */
    @PostMapping("/login")
    public Result<LoginResponse> login(@Validated @RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }

    /**
     * 获取当前用户。
     *
     * @return 用户资料
     */
    @GetMapping("/me")
    public Result<UserProfileResponse> me() {
        return Result.success(authService.me());
    }
}
