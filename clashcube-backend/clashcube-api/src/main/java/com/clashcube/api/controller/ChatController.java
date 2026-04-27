package com.clashcube.api.controller;

import com.clashcube.api.chat.ChatStreamRegistry;
import com.clashcube.api.dto.ApiResult;
import com.clashcube.api.dto.chat.ChatDtos.ChatSendRequest;
import com.clashcube.api.dto.chat.ChatDtos.ChatSendResponse;
import com.clashcube.api.dto.chat.ChatDtos.ChatSessionResponse;
import com.clashcube.api.security.UserPrincipal;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
  private static final String ACTION_NOT_SUPPORTED_CODE = "CHAT_ACTION_NOT_SUPPORTED";

  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;
  private final ChatStreamRegistry streamRegistry;

  public ChatController(
      ObjectProvider<JdbcTemplate> jdbcTemplateProvider,
      ChatStreamRegistry streamRegistry
  ) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
    this.streamRegistry = streamRegistry;
  }

  private static List<String> chunkUtf8(String text, int maxChars) {
    List<String> out = new ArrayList<>();
    for (int i = 0; i < text.length(); i += maxChars) {
      out.add(text.substring(i, Math.min(text.length(), i + maxChars)));
    }
    if (out.isEmpty()) {
      out.add(" ");
    }
    return out;
  }

  private boolean requiresRealExecutor(String text) {
    String normalized = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    if (normalized.isEmpty()) {
      return false;
    }
    boolean mentionsDouyin = normalized.contains("抖音") || normalized.contains("douyin");
    boolean mentionsPublish =
        normalized.contains("上传")
            || normalized.contains("发布")
            || normalized.contains("publish")
            || normalized.contains("upload");
    boolean mentionsSchedule =
        normalized.contains("定时")
            || normalized.contains("预约")
            || normalized.contains("schedule")
            || normalized.contains("scheduled");
    return mentionsDouyin && mentionsPublish && mentionsSchedule;
  }

  private boolean userOwnsDevice(JdbcTemplate jdbc, long userId, String deviceUuid) {
    Integer n = jdbc.queryForObject(
        "SELECT COUNT(*) FROM user_devices WHERE user_id = ? AND device_uuid = ?",
        Integer.class,
        userId,
        deviceUuid.trim()
    );
    return n != null && n > 0;
  }

  private boolean userChatEnabled(JdbcTemplate jdbc, long userId) {
    List<Integer> rows = jdbc.query(
        "SELECT chat_enabled FROM user_account_capability WHERE user_id = ?",
        (rs, rn) -> rs.getInt("chat_enabled"),
        userId
    );
    return !rows.isEmpty() && rows.get(0) != 0;
  }

  @GetMapping("/session/{deviceUuid}")
  public ResponseEntity<ApiResult<ChatSessionResponse>> chatSession(
      @PathVariable("deviceUuid") String deviceUuid,
      @AuthenticationPrincipal UserPrincipal principal
  ) {
    JdbcTemplate jdbc = jdbcTemplateProvider.getIfAvailable();
    if (jdbc == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(ApiResult.fail(503, "DB_NOT_CONFIGURED", null));
    }
    long userId = principal.userId();
    String dev = deviceUuid.trim();
    if (!userOwnsDevice(jdbc, userId, dev)) {
      return ResponseEntity.ok(ApiResult.fail(403, "设备未绑定或无权限", null));
    }
    if (!userChatEnabled(jdbc, userId)) {
      return ResponseEntity.ok(ApiResult.fail(403, "请先购买并配置 API Key", "ACCOUNT_KEY_REQUIRED"));
    }
    String sessionId = UUID.randomUUID().toString();
    streamRegistry.ensureQueue(sessionId);
    return ResponseEntity.ok(ApiResult.ok(new ChatSessionResponse(sessionId, dev)));
  }

  @PostMapping("/send")
  public ResponseEntity<ApiResult<ChatSendResponse>> send(
      @Valid @RequestBody ChatSendRequest req,
      @AuthenticationPrincipal UserPrincipal principal
  ) {
    JdbcTemplate jdbc = jdbcTemplateProvider.getIfAvailable();
    if (jdbc == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(ApiResult.fail(503, "DB_NOT_CONFIGURED", null));
    }
    long userId = principal.userId();
    String deviceUuid = req.deviceUuid().trim();
    if (!userOwnsDevice(jdbc, userId, deviceUuid)) {
      return ResponseEntity.ok(ApiResult.fail(403, "设备未绑定或无权限", null));
    }
    if (!userChatEnabled(jdbc, userId)) {
      return ResponseEntity.ok(ApiResult.fail(403, "请先购买并配置 API Key", "ACCOUNT_KEY_REQUIRED"));
    }

    String sessionId = req.sessionId() == null || req.sessionId().isBlank()
        ? UUID.randomUUID().toString()
        : req.sessionId().trim();
    String msgId = UUID.randomUUID().toString();

    if (requiresRealExecutor(req.text())) {
      return ResponseEntity.ok(ApiResult.fail(
          409,
          "当前 /api/chat 为联调模拟链路，未连接真实设备执行器；抖音上传与定时发布并未执行，请切换到真实执行后端后再重试。",
          ACTION_NOT_SUPPORTED_CODE));
    }

    streamRegistry.ensureQueue(sessionId);
    try {
      String reply =
          "（联调模拟回显）当前 /api/chat 未连接真实设备执行器，下面内容不代表任务已经执行成功：\n"
              + req.text().trim()
              + "\n如需执行真实动作，请切换到真实执行后端。";
      List<String> chunks = chunkUtf8(reply, 14);
      streamRegistry.enqueueChunks(sessionId, chunks);
    } catch (RuntimeException e) {
      streamRegistry.removeQueue(sessionId);
      throw e;
    }

    return ResponseEntity.ok(ApiResult.ok(new ChatSendResponse(msgId, sessionId, deviceUuid)));
  }

  @GetMapping(value = "/stream/{deviceUuid}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter stream(
      @PathVariable("deviceUuid") String deviceUuid,
      @RequestParam(value = "sessionId", required = false) String sessionIdCamel,
      @RequestParam(value = "session_id", required = false) String sessionIdSnake,
      @AuthenticationPrincipal UserPrincipal principal
  ) {
    SseEmitter emitter = new SseEmitter(TimeUnit.MINUTES.toMillis(3));
    String raw = sessionIdCamel != null && !sessionIdCamel.isBlank() ? sessionIdCamel : sessionIdSnake;
    if (raw == null || raw.isBlank()) {
      SseEmitter e = new SseEmitter(TimeUnit.SECONDS.toMillis(5));
      try {
        e.send(SseEmitter.event().name("chat_reply").data(
            errorPayload("", "BAD_REQUEST", "缺少 sessionId 或 session_id"),
            MediaType.APPLICATION_JSON));
        e.send(SseEmitter.event().name("done").data("done"));
        e.complete();
      } catch (IOException ex) {
        e.completeWithError(ex);
      }
      return e;
    }
    String sid = raw.trim();
    String dev = deviceUuid.trim();
    final long userId = principal.userId();
    CompletableFuture.runAsync(() -> {
      try {
        JdbcTemplate jdbc = jdbcTemplateProvider.getIfAvailable();
        if (jdbc == null) {
          emitter.completeWithError(new IllegalStateException("DB_NOT_CONFIGURED"));
          return;
        }
        if (!userOwnsDevice(jdbc, userId, dev)) {
          sendJsonEvent(emitter, "chat_reply", errorPayload(sid, "DEVICE_FORBIDDEN", "设备未绑定"));
          emitter.send(SseEmitter.event().name("done").data("done"));
          emitter.complete();
          return;
        }
        if (!userChatEnabled(jdbc, userId)) {
          sendJsonEvent(emitter, "chat_reply", errorPayload(sid, "ACCOUNT_KEY_REQUIRED", "未开通聊天能力"));
          emitter.send(SseEmitter.event().name("done").data("done"));
          emitter.complete();
          return;
        }

        // 先注册空队列，再等待 send 写入，避免“先连 SSE 后 send”时永远等不到队列。
        streamRegistry.ensureQueue(sid);
        emitter.send(SseEmitter.event().name("connected").data("connected"));

        LinkedBlockingQueue<String> q = streamRegistry.awaitQueue(sid);
        if (q == null) {
          sendJsonEvent(emitter, "chat_reply", errorPayload(sid, "CHAT_SESSION_NOT_FOUND", "会话未就绪"));
          emitter.send(SseEmitter.event().name("done").data("done"));
          emitter.complete();
          return;
        }

        List<String> parts = new ArrayList<>();
        while (true) {
          String part = q.poll(2, TimeUnit.MINUTES);
          if (part == null) {
            break;
          }
          if (ChatStreamRegistry.DONE.equals(part)) {
            break;
          }
          parts.add(part);
        }

        for (int i = 0; i < parts.size(); i++) {
          boolean last = i == parts.size() - 1;
          Map<String, Object> payload = new LinkedHashMap<>();
          payload.put("role", "assistant");
          payload.put("text", parts.get(i));
          payload.put("session_id", sid);
          payload.put("chunk_seq", i + 1);
          payload.put("is_final", last);
          payload.put("is_end", last);
          if (last) {
            payload.put("finish_reason", "stop");
          }
          sendJsonEvent(emitter, "chat_reply", payload);
        }

        if (parts.isEmpty()) {
          sendJsonEvent(emitter, "chat_reply", errorPayload(sid, "CHAT_EXECUTION_FAILED", "无回复内容"));
        }

        emitter.send(SseEmitter.event().name("done").data("done"));
        emitter.complete();
      } catch (Exception e) {
        emitter.completeWithError(e);
      } finally {
        streamRegistry.removeQueue(sid);
      }
    });
    return emitter;
  }

  private Map<String, Object> errorPayload(String sessionId, String code, String message) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("session_id", sessionId);
    m.put("error_code", code);
    m.put("error_message", message);
    return m;
  }

  private void sendJsonEvent(SseEmitter emitter, String eventName, Map<String, Object> payload) throws IOException {
    emitter.send(SseEmitter.event().name(eventName).data(payload, MediaType.APPLICATION_JSON));
  }
}
