package com.ghq.backend.enums;

/**
 * OpenClaw 原生配置下发状态。
 */
public enum OpenClawNativeApplyStatusEnum {
    IDLE,
    PENDING,
    WRITING,
    RESTARTING,
    APPLIED,
    FAILED,
    ROLLED_BACK
}
