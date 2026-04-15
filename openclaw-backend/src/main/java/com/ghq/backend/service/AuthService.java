package com.ghq.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ghq.backend.context.AuthContext;
import com.ghq.backend.dto.request.LoginRequest;
import com.ghq.backend.dto.response.LoginResponse;
import com.ghq.backend.dto.response.UserProfileResponse;
import com.ghq.backend.entity.UserInfo;
import com.ghq.backend.mapper.UserInfoMapper;
import com.ghq.backend.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 认证服务。
 */
@Slf4j
@Service
public class AuthService {

    private final UserInfoMapper userInfoMapper;
    private final JwtUtil jwtUtil;

    public AuthService(UserInfoMapper userInfoMapper, JwtUtil jwtUtil) {
        this.userInfoMapper = userInfoMapper;
        this.jwtUtil = jwtUtil;
    }

    /**
     * 开发期 mock 登录。
     *
     * @param request 登录请求
     * @return 登录结果
     */
    @Transactional(rollbackFor = Exception.class)
    public LoginResponse login(LoginRequest request) {
        UserInfo userInfo = userInfoMapper.selectOne(new LambdaQueryWrapper<UserInfo>()
                .eq(UserInfo::getOpenId, request.getOpenId())
                .last("limit 1"));
        if (userInfo == null) {
            userInfo = new UserInfo();
            userInfo.setOpenId(request.getOpenId());
            userInfo.setNickname(request.getNickname());
            userInfo.setAvatarUrl(request.getAvatarUrl());
            userInfoMapper.insert(userInfo);
            log.info("create mock user, userId={}, openId={}", userInfo.getId(), request.getOpenId());
        } else {
            userInfo.setNickname(request.getNickname());
            userInfo.setAvatarUrl(request.getAvatarUrl());
            userInfoMapper.updateById(userInfo);
        }
        return LoginResponse.builder()
                .token(jwtUtil.generateToken(userInfo.getId()))
                .userId(userInfo.getId())
                .openId(userInfo.getOpenId())
                .nickname(userInfo.getNickname())
                .avatarUrl(userInfo.getAvatarUrl())
                .build();
    }

    /**
     * 获取当前用户信息。
     *
     * @return 用户资料
     */
    public UserProfileResponse me() {
        UserInfo userInfo = userInfoMapper.selectById(AuthContext.getUserId());
        return UserProfileResponse.builder()
                .userId(userInfo.getId())
                .openId(userInfo.getOpenId())
                .nickname(userInfo.getNickname())
                .avatarUrl(userInfo.getAvatarUrl())
                .build();
    }
}
