package com.ghq.backend.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ghq.backend.entity.DeviceConfig;
import com.ghq.backend.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * OpenClaw 原生配置生成服务。
 */
@Service
public class OpenClawNativeConfigService {

    private static final String PROVIDER_NAME = "vortexaiapi";
    private static final String DEFAULT_API_TYPE = "openai-completions";

    private final ObjectMapper objectMapper;

    public OpenClawNativeConfigService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 构建 openclaw.json 内容。
     *
     * @param deviceConfig            设备配置
     * @param providerApiKeyPlaintext 上游 API Key
     * @return 稳定 JSON 字符串
     */
    public String buildConfigJson(DeviceConfig deviceConfig, String providerApiKeyPlaintext) {
        if (deviceConfig == null) {
            throw new BusinessException(400, "设备配置不存在");
        }
        if (!StringUtils.hasText(providerApiKeyPlaintext)) {
            throw new BusinessException(400, "缺少 providerApiKey，无法生成原生配置");
        }
        String modelId = extractModelId(deviceConfig.getLlmModel());
        if (!StringUtils.hasText(modelId)) {
            throw new BusinessException(400, "缺少 llmModel，无法生成原生配置");
        }
        String baseUrl = StringUtils.hasText(deviceConfig.getProviderBaseUrl())
                ? deviceConfig.getProviderBaseUrl().trim()
                : null;
        String apiType = StringUtils.hasText(deviceConfig.getProviderApiType())
                ? deviceConfig.getProviderApiType().trim()
                : DEFAULT_API_TYPE;

        Map<String, Object> root = new LinkedHashMap<>();
        Map<String, Object> providers = new LinkedHashMap<>();
        Map<String, Object> provider = new LinkedHashMap<>();
        provider.put("baseUrl", baseUrl);
        provider.put("apiKey", providerApiKeyPlaintext);
        provider.put("api", apiType);

        Map<String, Object> headers = new LinkedHashMap<>();
        headers.put("User-Agent", "ClashCube/1.0");
        headers.put("Accept", "application/json");
        provider.put("headers", headers);

        Map<String, Object> model = new LinkedHashMap<>();
        model.put("id", modelId);
        model.put("name", modelId);
        model.put("reasoning", Boolean.TRUE);
        model.put("input", Arrays.asList("text", "image"));

        Map<String, Object> cost = new LinkedHashMap<>();
        cost.put("input", 0);
        cost.put("output", 0);
        cost.put("cacheRead", 0);
        cost.put("cacheWrite", 0);
        model.put("cost", cost);
        model.put("contextWindow", 200000);
        model.put("maxTokens", 32768);
        provider.put("models", java.util.Collections.singletonList(model));

        providers.put(PROVIDER_NAME, provider);
        root.put("providers", providers);

        Map<String, Object> agents = new LinkedHashMap<>();
        Map<String, Object> defaults = new LinkedHashMap<>();
        Map<String, Object> modelConfig = new LinkedHashMap<>();
        modelConfig.put("primary", PROVIDER_NAME + "/" + modelId);
        defaults.put("model", modelConfig);
        agents.put("defaults", defaults);
        root.put("agents", agents);

        try {
            return objectMapper.writeValueAsString(root);
        } catch (JsonProcessingException exception) {
            throw new BusinessException(500, "生成原生配置失败");
        }
    }

    private String extractModelId(String modelRef) {
        if (!StringUtils.hasText(modelRef)) {
            return null;
        }
        String normalized = modelRef.trim();
        int index = normalized.lastIndexOf('/');
        if (index >= 0 && index + 1 < normalized.length()) {
            return normalized.substring(index + 1);
        }
        return normalized;
    }
}
