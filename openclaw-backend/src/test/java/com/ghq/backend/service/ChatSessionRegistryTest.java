package com.ghq.backend.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.lang.reflect.Field;
import java.util.Map;

class ChatSessionRegistryTest {

    private final ChatSessionRegistry registry = new ChatSessionRegistry();

    @AfterEach
    void tearDown() {
        registry.shutdown();
    }

    @Test
    void shouldKeepLatestEmitterWhenSameKeyReconnects() throws Exception {
        String key = "dev-1:99:persisted-session";
        SseEmitter firstEmitter = new SseEmitter(30_000L);
        SseEmitter secondEmitter = new SseEmitter(30_000L);

        registry.register("dev-1", key, firstEmitter);
        registry.register("dev-1", key, secondEmitter);

        Assertions.assertSame(secondEmitter, currentEmitter(key));
        Assertions.assertTrue(registry.getKeysByDeviceUuid("dev-1").contains(key));
    }

    @SuppressWarnings("unchecked")
    private SseEmitter currentEmitter(String key) throws Exception {
        Field field = ChatSessionRegistry.class.getDeclaredField("emitterMap");
        field.setAccessible(true);
        Map<String, SseEmitter> emitterMap = (Map<String, SseEmitter>) field.get(registry);
        return emitterMap.get(key);
    }
}
