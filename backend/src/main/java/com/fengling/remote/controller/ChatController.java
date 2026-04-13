package com.fengling.remote.controller;

import com.fengling.remote.entity.ApiResponse;
import com.fengling.remote.entity.ChatRequest;
import com.fengling.remote.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    /**
     * 获取可用的 AI 模型列表
     */
    @GetMapping("/providers")
    public ApiResponse<List<Map<String, Object>>> getProviders() {
        return ApiResponse.success(chatService.getAvailableProviders());
    }

    /**
     * SSE 流式对话接口（支持选择模型）
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(@Valid @RequestBody ChatRequest request, Authentication authentication) {
        String username = authentication.getName();
        return chatService.streamChat(request.getMessage(), request.getConversationId(), username, request.getProvider());
    }

    /**
     * 获取对话列表
     */
    @GetMapping("/conversations")
    public ApiResponse<?> getConversations(Authentication authentication) {
        String username = authentication.getName();
        return ApiResponse.success(chatService.getConversations(username));
    }

    /**
     * 获取对话消息历史
     */
    @GetMapping("/messages/{conversationId}")
    public ApiResponse<?> getMessages(@PathVariable String conversationId, Authentication authentication) {
        String username = authentication.getName();
        return ApiResponse.success(chatService.getMessages(conversationId, username));
    }

    /**
     * 搜索聊天记录（全文检索，依赖 Elasticsearch）
     */
    @GetMapping("/search")
    public ApiResponse<?> searchMessages(@RequestParam String keyword, Authentication authentication) {
        String username = authentication.getName();
        return ApiResponse.success(chatService.searchMessages(keyword, username));
    }

    /**
     * 普通对话接口（非流式，备用）
     */
    @PostMapping("/send")
    public ApiResponse<String> sendChat(@Valid @RequestBody ChatRequest request, Authentication authentication) {
        String username = authentication.getName();
        String response = chatService.generateResponse(request.getMessage(), request.getConversationId(), request.getProvider());
        return ApiResponse.success(response);
    }
}
