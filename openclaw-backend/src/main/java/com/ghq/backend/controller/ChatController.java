package com.ghq.backend.controller;

import com.ghq.backend.common.Result;
import com.ghq.backend.dto.request.ChatSendRequest;
import com.ghq.backend.dto.response.ChatSessionResponse;
import com.ghq.backend.dto.response.ChatSendResponse;
import com.ghq.backend.exception.BusinessException;
import com.ghq.backend.service.ChatService;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 聊天接口。
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /**
     * 发送聊天消息。
     *
     * @param request 请求
     * @return 发送结果
     */
    @PostMapping("/send")
    public Result<ChatSendResponse> send(@Validated @RequestBody ChatSendRequest request) {
        return Result.success(chatService.send(request));
    }

    /**
     * 获取或创建设备主会话。
     *
     * @param deviceUuid 设备 UUID
     * @return 会话信息
     */
    @GetMapping("/session/{deviceUuid}")
    public Result<ChatSessionResponse> session(@PathVariable String deviceUuid) {
        return Result.success(chatService.getOrCreateSession(deviceUuid));
    }

    /**
     * 建立 SSE 流。
     *
     * @param deviceUuid 设备 UUID
     * @param sessionId  会话 ID
     * @return emitter
     */
    @GetMapping("/stream/{deviceUuid}")
    public SseEmitter stream(@PathVariable String deviceUuid, @RequestParam String sessionId) {
        if (!StringUtils.hasText(sessionId)) {
            throw new BusinessException(400, "sessionId不能为空");
        }
        return chatService.stream(deviceUuid, sessionId);
    }
}
