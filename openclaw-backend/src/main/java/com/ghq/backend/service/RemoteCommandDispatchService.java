package com.ghq.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ghq.backend.config.RemoteCommandProperties;
import com.ghq.backend.dto.request.RemoteCommandRequest;
import com.ghq.backend.exception.BusinessException;
import com.ghq.backend.redis.RedisPublisher;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 远程命令下发器。
 */
@Service
public class RemoteCommandDispatchService {

    private final RedisPublisher redisPublisher;
    private final RemoteCommandProperties remoteCommandProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public RemoteCommandDispatchService(RedisPublisher redisPublisher,
                                        RemoteCommandProperties remoteCommandProperties,
                                        ObjectMapper objectMapper) {
        this.redisPublisher = redisPublisher;
        this.remoteCommandProperties = remoteCommandProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public void dispatch(String deviceUuid, String commandId, RemoteCommandRequest request, String operator) {
        String mode = normalizeMode(remoteCommandProperties.getDispatchMode());
        if ("gateway_http".equals(mode)) {
            dispatchByGatewayHttp(deviceUuid, commandId, request, operator);
            return;
        }
        redisPublisher.publishRemoteCmd(deviceUuid, commandId, request.getCommand(), request.getArgs(),
                request.getTimeoutSec(), request.getWorkDir(), operator, request.getReason());
    }

    private void dispatchByGatewayHttp(String deviceUuid, String commandId, RemoteCommandRequest request, String operator) {
        String baseUrl = remoteCommandProperties.getGatewayHttpBaseUrl();
        if (!StringUtils.hasText(baseUrl)) {
            throw new BusinessException(500, "未配置 remote-command gatewayHttpBaseUrl", "REMOTE_COMMAND_GATEWAY_HTTP_URL_MISSING");
        }
        String endpoint = baseUrl.trim();
        if (endpoint.endsWith("/")) {
            endpoint = endpoint.substring(0, endpoint.length() - 1);
        }
        endpoint += "/api/mock/downlink";

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("command_id", commandId);
        payload.put("command", request.getCommand());
        payload.put("args", request.getArgs());
        payload.put("timeout_sec", request.getTimeoutSec());
        payload.put("work_dir", request.getWorkDir());
        payload.put("operator", operator);
        payload.put("reason", request.getReason());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("deviceId", deviceUuid);
        body.put("msgId", commandId);
        body.put("type", "remote_cmd");
        body.put("payload", payload);

        try {
            String json = objectMapper.writeValueAsString(body);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BusinessException(502, "remote-command 下发失败", "REMOTE_COMMAND_DISPATCH_FAILED");
            }
        } catch (IOException | InterruptedException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new BusinessException(502, "remote-command 下发失败: " + exception.getMessage(),
                    "REMOTE_COMMAND_DISPATCH_FAILED");
        }
    }

    private String normalizeMode(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "gateway_http";
        }
        String mode = raw.trim().toLowerCase(Locale.ROOT);
        if ("redis".equals(mode) || "gateway_http".equals(mode)) {
            return mode;
        }
        return "gateway_http";
    }
}
