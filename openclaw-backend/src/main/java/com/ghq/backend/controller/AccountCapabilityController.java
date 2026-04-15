package com.ghq.backend.controller;

import com.ghq.backend.common.Result;
import com.ghq.backend.dto.request.MockActivateKeyRequest;
import com.ghq.backend.dto.response.AccountCapabilityResponse;
import com.ghq.backend.dto.response.MockActivateKeyResponse;
import com.ghq.backend.service.AccountCapabilityService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 账号能力接口。
 */
@RestController
@RequestMapping("/api/account")
public class AccountCapabilityController {

    private final AccountCapabilityService accountCapabilityService;

    public AccountCapabilityController(AccountCapabilityService accountCapabilityService) {
        this.accountCapabilityService = accountCapabilityService;
    }

    /**
     * 查询当前账号能力。
     *
     * @return 能力结果
     */
    @GetMapping("/capability")
    public Result<AccountCapabilityResponse> capability() {
        return Result.success(accountCapabilityService.getCurrentCapability());
    }

    /**
     * mock 开通账号能力。
     *
     * @param request 请求
     * @return 开通结果
     */
    @PostMapping("/mock/activate-key")
    public Result<MockActivateKeyResponse> activateMockKey(@Validated @RequestBody MockActivateKeyRequest request) {
        return Result.success(accountCapabilityService.activateMockCapability(request));
    }
}
