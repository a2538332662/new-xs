package com.ghq.backend.util;

import org.springframework.util.StringUtils;

/**
 * OpenClaw 模型引用规范化工具。
 */
public final class ModelRefUtil {

    private ModelRefUtil() {
    }

    /**
     * 将裸模型名规范化为 provider/model 形式。
     *
     * @param rawModel 原始模型名
     * @return 规范化后的模型名；无法识别时返回原值
     */
    public static String normalizeModelRef(String rawModel) {
        if (!StringUtils.hasText(rawModel)) {
            return rawModel;
        }
        String model = rawModel.trim();
        if (model.contains("/")) {
            return model;
        }
        if (model.startsWith("kimi-")) {
            return "moonshot/" + model;
        }
        return model;
    }
}
