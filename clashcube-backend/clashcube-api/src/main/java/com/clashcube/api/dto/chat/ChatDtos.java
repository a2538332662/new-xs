package com.clashcube.api.dto.chat;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public class ChatDtos {
  /** 兼容 OpenClaw / 小龙虾 联调面板常用 snake_case 与小程序 camelCase */
  public record ChatSendRequest(
      @NotBlank
      @JsonProperty("deviceUuid")
      @JsonAlias("device_uuid")
      String deviceUuid,
      @NotBlank String text,
      /** 可省略，由后端生成新会话 */
      @JsonProperty("sessionId")
      @JsonAlias("session_id")
      String sessionId,
      boolean stream
  ) {}

  public record ChatSendResponse(
      @JsonProperty("msgId") String msgId,
      @JsonProperty("sessionId") String sessionId,
      @JsonProperty("deviceUuid") String deviceUuid
  ) {}

  /** GET /api/chat/session/{deviceUuid} — 与联调面板「获取会话」一致，预注册流队列便于先连 SSE 再 send */
  public record ChatSessionResponse(
      @JsonProperty("sessionId") String sessionId,
      @JsonProperty("deviceUuid") String deviceUuid
  ) {}
}
