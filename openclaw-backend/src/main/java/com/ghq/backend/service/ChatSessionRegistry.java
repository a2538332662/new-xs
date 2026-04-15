package com.ghq.backend.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.PreDestroy;
import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/**
 * SSE 会话注册表。
 */
@Slf4j
@Component
public class ChatSessionRegistry {

    private static final long HEARTBEAT_INTERVAL_SECONDS = 15L;

    private final Map<String, SseEmitter> emitterMap = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> keysByDeviceUuid = new ConcurrentHashMap<>();
    private final Map<String, String> deviceUuidByKey = new ConcurrentHashMap<>();
    private final Map<String, ScheduledFuture<?>> heartbeatTasks = new ConcurrentHashMap<>();
    private final ScheduledExecutorService heartbeatExecutor = Executors.newSingleThreadScheduledExecutor(new HeartbeatThreadFactory());

    /**
     * 注册 SSE 会话。
     *
     * @param deviceUuid 设备 UUID
     * @param key     唯一键
     * @param emitter emitter
     */
    public void register(String deviceUuid, String key, SseEmitter emitter) {
        SseEmitter oldEmitter = emitterMap.put(key, emitter);
        deviceUuidByKey.put(key, deviceUuid);
        if (oldEmitter != null && oldEmitter != emitter) {
            oldEmitter.complete();
        }
        cancelHeartbeat(key);
        keysByDeviceUuid.computeIfAbsent(deviceUuid, ignored -> ConcurrentHashMap.newKeySet()).add(key);
        heartbeatTasks.put(key, heartbeatExecutor.scheduleAtFixedRate(
                () -> send(key, "ping", "ping"),
                HEARTBEAT_INTERVAL_SECONDS,
                HEARTBEAT_INTERVAL_SECONDS,
                TimeUnit.SECONDS));
        emitter.onCompletion(() -> remove(deviceUuid, key, emitter));
        emitter.onTimeout(() -> remove(deviceUuid, key, emitter));
        emitter.onError(throwable -> remove(deviceUuid, key, emitter));
    }

    /**
     * 发送 SSE 事件。
     *
     * @param key   会话键
     * @param event 事件名
     * @param data  数据
     */
    public void send(String key, String event, Object data) {
        SseEmitter emitter = emitterMap.get(key);
        if (emitter == null) {
            return;
        }
        try {
            emitter.send(SseEmitter.event().name(event).data(data));
        } catch (IOException exception) {
            removeByKey(key, emitter);
            log.warn("send sse failed, key={}", key, exception);
        }
    }

    /**
     * 查询设备对应的活跃 SSE 键。
     *
     * @param deviceUuid 设备 UUID
     * @return 活跃键集合
     */
    public Set<String> getKeysByDeviceUuid(String deviceUuid) {
        Set<String> keys = keysByDeviceUuid.get(deviceUuid);
        if (keys == null || keys.isEmpty()) {
            return Collections.emptySet();
        }
        return new HashSet<>(keys);
    }

    /**
     * 构建会话键。
     *
     * @param deviceUuid 设备 UUID
     * @param userId     用户 ID
     * @param sessionId  会话 ID
     * @return 键
     */
    public String buildKey(String deviceUuid, Long userId, String sessionId) {
        return deviceUuid + ":" + userId + ":" + sessionId;
    }

    private void remove(String deviceUuid, String key, SseEmitter emitter) {
        removeByKey(key, emitter);
    }

    private boolean removeByKey(String key, SseEmitter expectedEmitter) {
        boolean removed = expectedEmitter == null ? emitterMap.remove(key) != null : emitterMap.remove(key, expectedEmitter);
        if (!removed) {
            return false;
        }
        cancelHeartbeat(key);
        String deviceUuid = deviceUuidByKey.remove(key);
        if (deviceUuid != null) {
            cleanupDeviceKey(deviceUuid, key);
        }
        return true;
    }

    private void cleanupDeviceKey(String deviceUuid, String key) {
        Set<String> keys = keysByDeviceUuid.get(deviceUuid);
        if (keys == null) {
            return;
        }
        keys.remove(key);
        if (keys.isEmpty()) {
            keysByDeviceUuid.remove(deviceUuid, keys);
        }
    }

    private void cancelHeartbeat(String key) {
        ScheduledFuture<?> future = heartbeatTasks.remove(key);
        if (future != null) {
            future.cancel(true);
        }
    }

    @PreDestroy
    public void shutdown() {
        heartbeatExecutor.shutdownNow();
    }

    private static final class HeartbeatThreadFactory implements ThreadFactory {

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "chat-sse-heartbeat");
            thread.setDaemon(true);
            return thread;
        }
    }
}
