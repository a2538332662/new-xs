package com.ghq.backend.util;

/**
 * 脱敏工具。
 */
public final class MaskUtil {

    private MaskUtil() {
    }

    /**
     * 对 API Key 做脱敏。
     *
     * @param apiKey 原始 key
     * @return 脱敏结果
     */
    public static String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.length() <= 8) {
            return "****";
        }
        return apiKey.substring(0, 4) + "***" + apiKey.substring(apiKey.length() - 4);
    }
}
