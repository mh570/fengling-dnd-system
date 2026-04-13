package com.fengling.remote.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fengling.remote.config.AiProviderConfig;
import com.fengling.remote.config.AiProviderConfig.ProviderSettings;
import com.fengling.remote.document.ChatMessageDocument;
import com.fengling.remote.entity.ChatConversation;
import com.fengling.remote.entity.ChatMessage;
import com.fengling.remote.repository.ChatConversationRepository;
import com.fengling.remote.repository.ChatMessageRepository;
import com.fengling.remote.repository.ChatMessageSearchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 聊天服务 - 支持多 AI 模型切换 + 智能场景路由
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final ChatConversationRepository conversationRepository;
    @Autowired(required = false)
    private ChatMessageSearchRepository searchRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;
    private final AiProviderConfig aiProviderConfig;
    private final OllamaService ollamaService;
    private final SceneDetectorService sceneDetectorService;

    private final ExecutorService executor = Executors.newCachedThreadPool();

    private static final String CONTEXT_KEY_PREFIX = "chat:context:";
    private static final int MAX_CONTEXT_MESSAGES = 20;

    /**
     * 获取所有可用的 AI 模型列表
     */
    public List<Map<String, Object>> getAvailableProviders() {
        return aiProviderConfig.getAllProviders().entrySet().stream()
                .map(entry -> {
                    Map<String, Object> info = new LinkedHashMap<>();
                    info.put("id", entry.getKey());
                    ProviderSettings s = entry.getValue();
                    info.put("name", s.getName());
                    info.put("model", s.getModel());
                    info.put("icon", s.getIcon());
                    info.put("configured", s.isConfigured());
                    info.put("isDefault", entry.getKey().equals(aiProviderConfig.getDefaultProviderKey()));
                    return info;
                })
                .collect(Collectors.toList());
    }

    public SseEmitter streamChat(String message, String conversationId, String username, String providerId) {
        log.info("streamChat 被调用: conv={}, provider={}, user={}", conversationId, providerId, username);
        SseEmitter emitter = new SseEmitter(300000L); // 5 分钟超时

        if (message == null || message.isBlank() || conversationId == null || conversationId.isBlank()) {
            try {
                emitter.send(SseEmitter.event().data("{\"content\":\"消息内容或对话ID不能为空。\"}"));
                emitter.send(SseEmitter.event().data("[DONE]"));
                emitter.complete();
            } catch (IOException e) {
                emitter.completeWithError(e);
            }
            return emitter;
        }

        emitter.onCompletion(() -> {});
        emitter.onTimeout(emitter::complete);
        emitter.onError(e -> emitter.complete());

        // 捕获当前 SecurityContext 并传递给异步线程
        final var securityContext = org.springframework.security.core.context.SecurityContextHolder.getContext();

        executor.submit(() -> {
            // 在异步线程中恢复 SecurityContext
            org.springframework.security.core.context.SecurityContextHolder.setContext(securityContext);
            try {
                log.info("SSE stream 开始处理: conv={}, provider={}", conversationId, providerId);

                // 1. 保存用户消息到 MySQL
                saveUserMessage(conversationId, username, message);

                // 2. 获取上下文
                List<Map<String, String>> context = getOrCreateContext(conversationId, username);
                context.add(Map.of("role", "user", "content", message));

                // 3. 智能路由：每条消息都检测场景，支持对话中动态切换模型
                String usedProvider = providerId;
                String fullResponse = null;

                // 检测当前消息的场景
                SceneDetectorService.SceneType scene = sceneDetectorService.detectScene(message);
                String sceneDesc = sceneDetectorService.getSceneDescription(scene);
                String recommendedProvider = sceneDetectorService.getRecommendedProvider(scene);

                if (providerId == null || providerId.isBlank()) {
                    // 自动路由模式：根据场景自动选择模型
                    usedProvider = recommendedProvider;
                    log.info("智能路由: [{}] -> {}", scene.getDescription(), usedProvider);
                } else {
                    // 手动选择模式：仍然检测场景，实现对话中动态切换
                    if ("ollama".equals(providerId)) {
                        // 用户选择"ollama本地"或"Ollama本地" → 根据场景动态选择子模型
                        if (scene == SceneDetectorService.SceneType.ADULT
                                || scene == SceneDetectorService.SceneType.EMOTIONAL) {
                            usedProvider = "ollama-adult"; // dolphin-mistral
                            log.info("场景切换: [{}] -> dolphin-mistral (原选择: ollama本地)", scene.getDescription());
                        } else if (scene == SceneDetectorService.SceneType.DND) {
                            usedProvider = "ollama-dnd"; // hermes3
                            log.info("场景切换: [{}] -> hermes3 (原选择: ollama本地)", scene.getDescription());
                        } else {
                            // 普通对话：fallback 到通义千问（云端）
                            usedProvider = "qwen";
                            log.info("场景切换: [{}] -> 通义千问 (原选择: ollama本地)", scene.getDescription());
                        }
                    } else if (providerId.startsWith("ollama-")) {
                        // 选择了具体 Ollama 子模型，检查是否需要切换
                        SceneDetectorService.SceneType currentScene =
                                sceneDetectorService.detectScene(message);
                        if (currentScene != scene) {
                            log.info("场景变化: {} -> {}，切换模型", scene.getDescription(), currentScene.getDescription());
                            scene = currentScene;
                            sceneDesc = sceneDetectorService.getSceneDescription(currentScene);
                            usedProvider = sceneDetectorService.getRecommendedProvider(currentScene);
                        }
                    } else {
                        // 其他云端模型选择：如果检测到成人场景，强制切换到 dolphin-mistral
                        if (scene == SceneDetectorService.SceneType.ADULT
                                || scene == SceneDetectorService.SceneType.EMOTIONAL) {
                            log.info("成人场景检测到，强制切换: {} -> dolphin-mistral", providerId);
                            usedProvider = "ollama-adult";
                            sceneDesc = sceneDetectorService.getSceneDescription(scene);
                        }
                    }
                }

                // 执行调用
                if (usedProvider.startsWith("ollama-")) {
                    fullResponse = callOllamaStream(usedProvider, context, emitter);
                } else {
                    // 使用云端 API
                    ProviderSettings provider = aiProviderConfig.getProvider(usedProvider);
                    if (provider != null && provider.isConfigured()) {
                        fullResponse = callAiStream(context, emitter, provider);
                    }
                }

                // 如果 API 调用失败或无 API Key，使用本地回复
                if (fullResponse == null || fullResponse.isEmpty()) {
                    log.info("使用本地回复");
                    fullResponse = generateLocalResponse(message);
                    String[] words = splitResponse(fullResponse);
                    for (String word : words) {
                        if (word.isEmpty()) continue;
                        emitter.send(SseEmitter.event()
                                .data("{\"content\":\"" + escapeJson(word) + "\"}"));
                        Thread.sleep(20 + (long) (Math.random() * 30));
                    }
                }

                // 5. 保存 AI 回复到 MySQL
                saveAssistantMessage(conversationId, username, fullResponse);

                // 6. 更新上下文
                context.add(Map.of("role", "assistant", "content", fullResponse));
                saveContextToRedis(conversationId, context);

                // 7. 索引到 ES
                indexToElasticsearch(conversationId, username, "user", message);
                indexToElasticsearch(conversationId, username, "assistant", fullResponse);

                emitter.send(SseEmitter.event().data("[DONE]"));
                emitter.complete();
            } catch (IOException | InterruptedException e) {
                emitter.completeWithError(e);
            } catch (Exception e) {
                log.error("聊天处理异常", e);
                try {
                    emitter.send(SseEmitter.event().data("{\"content\":\"抱歉，处理消息时出现错误: " + e.getMessage() + "\"}"));
                    emitter.send(SseEmitter.event().data("[DONE]"));
                    emitter.complete();
                } catch (IOException ex) {
                    emitter.completeWithError(ex);
                }
            }
        });

        return emitter;
    }

    /**
     * 调用 Ollama 本地模型（SSE 流式）
     */
    private String callOllamaStream(String providerId, List<Map<String, String>> context, SseEmitter emitter) throws IOException {
        String model;
        if ("ollama-adult".equals(providerId)) {
            model = ollamaService.getAdultModel();
        } else if ("ollama-dnd".equals(providerId)) {
            model = ollamaService.getDndModel();
        } else {
            model = ollamaService.getAdultModel();
        }

        // 检查 Ollama 是否可用
        if (!ollamaService.isAvailable()) {
            log.warn("Ollama 服务不可用，尝试备用方案");
            return null;
        }

        return ollamaService.generateStream(model, context, emitter);
    }

    /**
     * 调用 AI API 流式输出（通用，支持所有 OpenAI 兼容格式）
     */
    private String callAiStream(List<Map<String, String>> context, SseEmitter emitter, ProviderSettings provider) {
        try {
            String url = provider.getApiUrl();

            // 先发送模型名称事件
            try {
                emitter.send(SseEmitter.event().data("{\"model\":\"" + provider.getModel() + "\"}"));
            } catch (IOException e) {
                log.warn("发送模型名称失败: {}", e.getMessage());
            }

            // 构建请求体
            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", provider.getModel());
            requestBody.put("max_tokens", provider.getMaxTokens());
            requestBody.put("temperature", provider.getTemperature());
            requestBody.put("stream", true);

            List<Map<String, String>> recentContext = context.size() > MAX_CONTEXT_MESSAGES
                    ? context.subList(context.size() - MAX_CONTEXT_MESSAGES, context.size())
                    : context;
            requestBody.put("messages", recentContext);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(provider.getApiKey());

            HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(requestBody), headers);

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode() != HttpStatus.OK) {
                log.error("AI API 调用失败: provider={}, status={}, body={}",
                        provider.getName(), response.getStatusCode(), response.getBody());
                return null;
            }

            // 解析 SSE 响应
            StringBuilder fullContent = new StringBuilder();
            String body = response.getBody();
            if (body == null) return null;

            for (String line : body.split("\n")) {
                line = line.trim();
                if (!line.startsWith("data:")) continue;
                String data = line.substring(5).trim();
                if ("[DONE]".equals(data)) break;

                try {
                    JsonNode node = objectMapper.readTree(data);
                    JsonNode choices = node.get("choices");
                    if (choices != null && choices.size() > 0) {
                        JsonNode delta = choices.get(0).get("delta");
                        if (delta != null && delta.has("content")) {
                            String content = delta.get("content").asText("");
                            if (!content.isEmpty()) {
                                fullContent.append(content);
                                emitter.send(SseEmitter.event()
                                        .data("{\"content\":\"" + escapeJson(content) + "\"}"));
                            }
                        }
                    }
                } catch (Exception e) {
                    log.debug("解析 SSE 数据跳过: {}", data);
                }
            }

            return fullContent.toString();
        } catch (Exception e) {
            log.error("调用 AI API 失败: provider={}", provider.getName(), e);
            return null;
        }
    }

    /**
     * 非流式对话接口
     */
    public String generateResponse(String message, String conversationId, String providerId) {
        ProviderSettings provider = aiProviderConfig.getProvider(providerId);
        if (provider != null && provider.isConfigured()) {
            try {
                List<Map<String, String>> context = getOrCreateContext(conversationId, "system");
                context.add(Map.of("role", "user", "content", message));

                Map<String, Object> requestBody = new LinkedHashMap<>();
                requestBody.put("model", provider.getModel());
                requestBody.put("max_tokens", provider.getMaxTokens());
                requestBody.put("temperature", provider.getTemperature());
                requestBody.put("stream", false);
                requestBody.put("messages", context);

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.setBearerAuth(provider.getApiKey());

                HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(requestBody), headers);
                ResponseEntity<String> response = restTemplate.exchange(provider.getApiUrl(), HttpMethod.POST, entity, String.class);

                if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                    JsonNode node = objectMapper.readTree(response.getBody());
                    JsonNode choices = node.get("choices");
                    if (choices != null && choices.size() > 0) {
                        JsonNode msg = choices.get(0).get("message");
                        if (msg != null && msg.has("content")) {
                            return msg.get("content").asText();
                        }
                    }
                }
            } catch (Exception e) {
                log.error("非流式 API 调用失败，降级本地回复", e);
            }
        }
        return generateLocalResponse(message);
    }

    // ==================== 本地回复（降级方案） ====================

    private String generateLocalResponse(String message) {
        String lower = message.toLowerCase();

        if (lower.contains("你好") || lower.contains("hello") || lower.contains("hi") || lower.contains("你是谁")) {
            return "你好！我是凤铃 AI 助手，很高兴为你服务。\n\n我可以帮你完成以下任务：\n- 回答技术问题\n- 编写和优化代码\n- 分析系统运行状况\n- 提供架构建议\n\n请问有什么需要帮助的？";
        }

        if (lower.contains("排序") || lower.contains("sort")) {
            return "### Python 排序算法\n\n**1. 快速排序 (Quick Sort)**\n```python\ndef quick_sort(arr):\n    if len(arr) <= 1:\n        return arr\n    pivot = arr[len(arr) // 2]\n    left = [x for x in arr if x < pivot]\n    middle = [x for x in arr if x == pivot]\n    right = [x for x in arr if x > pivot]\n    return quick_sort(left) + middle + quick_sort(right)\n```\n\n时间复杂度：快速排序平均 O(n log n)，冒泡排序 O(n²)";
        }

        if (lower.contains("微服务") || lower.contains("microservice")) {
            return "### 微服务架构详解\n\n微服务是一种架构风格，将应用程序构建为一组小型、独立部署的服务。\n\n**核心特性：**\n- 服务独立部署和扩展\n- 每个服务拥有独立数据库\n- 通过 API 或消息队列通信\n\n**推荐技术栈：**\n- 注册中心：Nacos / Consul\n- API 网关：Spring Cloud Gateway\n- 消息队列：RabbitMQ / Kafka";
        }

        return "我已收到你的消息：「" + message + "」\n\n让我来为你分析和处理。\n\n**技术支持**\n- 代码编写与调试\n- 架构设计与优化\n\n**系统管理**\n- 进程监控与管理\n- 系统资源分析\n\nAI 对话服务暂时不可用，请检查后端服务是否正常运行。";
    }

    // ==================== 上下文管理 ====================

    private List<Map<String, String>> getOrCreateContext(String conversationId, String username) {
        String redisKey = CONTEXT_KEY_PREFIX + conversationId;
        String cached = redisTemplate.opsForValue().get(redisKey);

        if (cached != null) {
            try {
                @SuppressWarnings("unchecked")
                List<Map<String, String>> context = objectMapper.readValue(cached, List.class);
                return context;
            } catch (JsonProcessingException e) {
                log.warn("解析 Redis 上下文失败，从 MySQL 加载", e);
            }
        }

        List<ChatMessage> messages = chatMessageRepository
                .findByConversationIdOrderByCreatedAtAsc(conversationId);
        List<Map<String, String>> context = new ArrayList<>();
        for (ChatMessage msg : messages) {
            if (context.size() >= MAX_CONTEXT_MESSAGES) break;
            context.add(Map.of("role", msg.getRole(), "content", msg.getContent()));
        }
        return context;
    }

    private void saveContextToRedis(String conversationId, List<Map<String, String>> context) {
        try {
            List<Map<String, String>> trimmed = context.size() > MAX_CONTEXT_MESSAGES
                    ? context.subList(context.size() - MAX_CONTEXT_MESSAGES, context.size())
                    : context;
            String json = objectMapper.writeValueAsString(trimmed);
            redisTemplate.opsForValue().set(CONTEXT_KEY_PREFIX + conversationId, json, 2, TimeUnit.HOURS);
        } catch (JsonProcessingException e) {
            log.warn("保存上下文到 Redis 失败", e);
        }
    }

    // ==================== 数据持久化 ====================

    private void saveUserMessage(String conversationId, String username, String content) {
        ensureConversation(conversationId, username, content);
        ChatMessage message = ChatMessage.builder()
                .conversationId(conversationId)
                .role("user")
                .content(content)
                .username(username)
                .createdAt(LocalDateTime.now())
                .build();
        chatMessageRepository.save(message);
    }

    private void saveAssistantMessage(String conversationId, String username, String content) {
        ChatMessage message = ChatMessage.builder()
                .conversationId(conversationId)
                .role("assistant")
                .content(content)
                .username(username)
                .createdAt(LocalDateTime.now())
                .build();
        chatMessageRepository.save(message);
        conversationRepository.findByConversationId(conversationId)
                .ifPresent(conv -> {
                    conv.setUpdatedAt(LocalDateTime.now());
                    conversationRepository.save(conv);
                });
    }

    private void ensureConversation(String conversationId, String username, String firstMessage) {
        if (!conversationRepository.existsByConversationId(conversationId)) {
            String title = firstMessage.length() > 50
                    ? firstMessage.substring(0, 50) + "..."
                    : firstMessage;
            ChatConversation conversation = ChatConversation.builder()
                    .conversationId(conversationId)
                    .username(username)
                    .title(title)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            conversationRepository.save(conversation);
        }
    }

    private void indexToElasticsearch(String conversationId, String username, String role, String content) {
        try {
            ChatMessageDocument doc = ChatMessageDocument.builder()
                    .id(UUID.randomUUID().toString())
                    .conversationId(conversationId)
                    .role(role)
                    .content(content)
                    .username(username)
                    .createdAt(LocalDateTime.now())
                    .build();
            searchRepository.save(doc);
        } catch (Exception e) {
            log.warn("索引到 Elasticsearch 失败（不影响主流程）: {}", e.getMessage());
        }
    }

    // ==================== 公共查询方法 ====================

    public List<ChatMessageDocument> searchMessages(String keyword, String username) {
        try {
            return searchRepository.findByContentAndUsername(keyword, username);
        } catch (Exception e) {
            log.warn("Elasticsearch 搜索失败: {}", e.getMessage());
            return List.of();
        }
    }

    public List<ChatConversation> getConversations(String username) {
        return conversationRepository.findByUsernameOrderByUpdatedAtDesc(username);
    }

    public List<ChatMessage> getMessages(String conversationId, String username) {
        return conversationRepository.findByConversationId(conversationId)
                .map(conv -> {
                    if (!conv.getUsername().equals(username)) return List.<ChatMessage>of();
                    return chatMessageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
                })
                .orElse(List.of());
    }

    // ==================== 工具方法 ====================

    private String[] splitResponse(String response) {
        StringBuilder sb = new StringBuilder();
        java.util.List<String> chunks = new java.util.ArrayList<>();
        for (int i = 0; i < response.length(); i++) {
            char c = response.charAt(i);
            sb.append(c);
            if (c == '\n' || c == '\u3002' || c == '\uff0c' || c == '\uff01' || c == '\uff1f'
                    || c == '.' || c == ',' || c == ' ' || c == ':'
                    || (sb.length() >= 8 && i % 5 == 0)) {
                chunks.add(sb.toString());
                sb = new StringBuilder();
            }
        }
        if (sb.length() > 0) chunks.add(sb.toString());
        return chunks.toArray(new String[0]);
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
