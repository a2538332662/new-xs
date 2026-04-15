package com.ghq.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ghq.backend.entity.DeviceConfig;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class OpenClawNativeConfigServiceTest {

    private final OpenClawNativeConfigService service = new OpenClawNativeConfigService(new ObjectMapper());

    @Test
    void shouldBuildNativeConfigJson() throws Exception {
        DeviceConfig deviceConfig = new DeviceConfig();
        deviceConfig.setLlmModel("openai/gpt-5.4");
        deviceConfig.setProviderBaseUrl("https://gateway.example.com/v1");
        deviceConfig.setProviderApiType("openai-completions");

        String json = service.buildConfigJson(deviceConfig, "sk-test");
        JsonNode root = new ObjectMapper().readTree(json);

        Assertions.assertEquals("https://gateway.example.com/v1",
                root.path("providers").path("vortexaiapi").path("baseUrl").asText());
        Assertions.assertEquals("sk-test",
                root.path("providers").path("vortexaiapi").path("apiKey").asText());
        Assertions.assertEquals("gpt-5.4",
                root.path("providers").path("vortexaiapi").path("models").get(0).path("id").asText());
        Assertions.assertEquals("vortexaiapi/gpt-5.4",
                root.path("agents").path("defaults").path("model").path("primary").asText());
    }
}
