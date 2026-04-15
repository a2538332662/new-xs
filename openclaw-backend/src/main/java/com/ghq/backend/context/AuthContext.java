package com.ghq.backend.context;

/**
 * 当前请求登录上下文。
 */
public final class AuthContext {

    private static final ThreadLocal<Long> USER_ID_HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    /**
     * 设置用户 ID。
     *
     * @param userId 用户 ID
     */
    public static void setUserId(Long userId) {
        USER_ID_HOLDER.set(userId);
    }

    /**
     * 获取用户 ID。
     *
     * @return 用户 ID
     */
    public static Long getUserId() {
        return USER_ID_HOLDER.get();
    }

    /**
     * 清理上下文。
     */
    public static void clear() {
        USER_ID_HOLDER.remove();
    }
}
