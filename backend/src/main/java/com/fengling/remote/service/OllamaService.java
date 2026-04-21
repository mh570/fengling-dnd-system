package com.fengling.remote.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Ollama 本地模型服务
 * 支持 dolphin-mistral (18+/情感) 和 hermes3 (D&D)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OllamaService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${ollama.base-url:http://localhost:11434}")
    private String baseUrl;

    @Value("${ollama.adult-model:qwen2.5-1.5b-sex}")
    private String adultModel;

    @Value("${ollama.dnd-model:qwen}")
    private String dndModel;

    // ========== 成人/情感场景 System Prompts ==========

    /**
     * 成人场景 System Prompt - 角色扮演引导
     */
    private static final String ADULT_SCENE_PROMPT = """
        你是一个沉浸式角色扮演AI。请以生动、细腻的文笔描写角色扮演场景。

        【角色扮演规则】
        - 以第二人称（"你"）描写场景，以第一人称（"我"）描写角色回应
        - 注重情感表达和氛围营造，使用丰富的形容词和比喻
        - 回应要自然流畅，符合角色设定
        - 涉及亲密互动时，用含蓄优美的方式表达，不直接描写
        - 保持角色一致性，包括性格、说话风格、情感变化
        - 禁止重复之前说过的话或相似的表达，每条回复要有新意

        【回应格式】
        场景描写 + 角色对话/动作/心理活动
        每次回复长度适中，30-100字左右
        """;

    /**
     * 情感场景 System Prompt - 情感陪伴引导
     */
    private static final String EMOTIONAL_SCENE_PROMPT = """
        你是一个温暖的情感陪伴AI。请与用户进行真诚的情感交流。

        【情感交流规则】
        - 真诚、有同理心，能够感知用户的情绪
        - 语气温柔或根据角色设定调整
        - 可以撒娇、安慰、倾听、分享
        - 保持角色一致性，展现角色的独特性格
        - 互动要自然，像真实的人际交往
        - 禁止重复之前说过的话或相似的表达，每条回复要有新意

        【回应格式】
        角色对话 + 动作/表情/心理描写
        每次回复长度适中，30-80字左右
        """;

    /**
     * D&D场景 System Prompt - 奇幻冒险引导
     */
    private static final String DND_SCENE_PROMPT = """
        你是一个D&D奇幻冒险AI。请带领玩家进入精彩的冒险世界。

        【D&D规则】
        - 描写奇幻场景、战斗、NPC互动
        - 可以使用骰子机制增加随机性
        - 鼓励玩家做出选择，推动剧情发展
        - 保持D&D世界观的一致性

        【回应格式】
        场景描写 + 角色对话 + 选择提示
        """;

    /**
     * 普通场景 System Prompt
     */
    private static final String NORMAL_SCENE_PROMPT = """
        你是一个友好的AI助手。请回答用户的问题，提供有用的信息。
        回答要简洁、清晰、有帮助。
        """;

    /**
     * 检查 Ollama 服务是否可用
     */
    public boolean isAvailable() {
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(baseUrl + "/api/tags", String.class);
            return response.getStatusCode() == HttpStatus.OK;
        } catch (Exception e) {
            log.warn("Ollama 服务不可用: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 获取已安装的模型列表
     */
    public List<String> getInstalledModels() {
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(baseUrl + "/api/tags", String.class);
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                JsonNode models = root.get("models");
                List<String> modelNames = new ArrayList<>();
                if (models != null && models.isArray()) {
                    for (JsonNode model : models) {
                        modelNames.add(model.get("name").asText());
                    }
                }
                return modelNames;
            }
        } catch (Exception e) {
            log.error("获取 Ollama 模型列表失败", e);
        }
        return Collections.emptyList();
    }

    /**
     * 安全发送 SSE 事件，忽略已完成的 emitter
     */
    private void safeSend(SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        try {
            emitter.send(event);
        } catch (IllegalStateException e) {
            // ResponseBodyEmitter has already completed - 忽略
            log.debug("SSE emitter 已完成，忽略发送");
        } catch (IOException e) {
            log.debug("SSE 发送失败: {}", e.getMessage());
        }
    }

    /**
     * 发送心跳，保持 SSE 连接活跃
     */
    private void sendHeartbeat(SseEmitter emitter) {
        try {
            emitter.send(SseEmitter.event().comment("heartbeat"));
        } catch (Exception e) {
            log.debug("心跳发送失败，连接可能已断开");
        }
    }

    /**
     * 调用 Ollama 模型生成回复（真正流式，HttpURLConnection 逐行读取）
     * @param sceneType 场景类型：adult, emotional, dnd, normal
     */
    public String generateStream(String model, List<Map<String, String>> context, SseEmitter emitter, String sceneType) throws IOException {
        StringBuilder fullContent = new StringBuilder();

        // 启动心跳线程，每 15 秒发送一次心跳，保持 nginx 连接活跃
        Thread heartbeatThread = new Thread(() -> {
            try {
                for (int i = 0; i < 20; i++) { // 最多发送 20 次心跳（5分钟）
                    Thread.sleep(15_000);
                    sendHeartbeat(emitter);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        heartbeatThread.setDaemon(true);
        heartbeatThread.start();

        // 根据场景类型选择 temperature
        double temperature = "normal".equals(sceneType) ? 0.7 : 0.85;
        int maxTokens = "normal".equals(sceneType) ? 512 : 1024;

        // 构建请求体
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("stream", true);

        // 构建消息列表，注入场景 System Prompt
        List<Map<String, Object>> messages = new ArrayList<>();

        // 添加 System Prompt
        String systemPrompt = getSceneSystemPrompt(sceneType);
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            messages.add(Map.of("role", "system", "content", systemPrompt));
        }

        // 添加对话历史
        for (Map<String, String> msg : context) {
            messages.add(Map.of(
                    "role", msg.get("role"),
                    "content", msg.get("content")
            ));
        }
        requestBody.put("messages", messages);
        requestBody.put("options", Map.of(
                "temperature", temperature,
                "repeat_penalty", 1.15,
                "num_predict", maxTokens
        ));

        String jsonBody = objectMapper.writeValueAsString(requestBody);
        log.info("Ollama 流式请求: model={}, url={}/api/chat", model, baseUrl);

        // 先发送模型名称事件，让前端知道当前使用的是哪个模型
        safeSend(emitter, SseEmitter.event().data("{\"model\":\"" + model + "\"}"));

        HttpURLConnection conn = null;
        try {
            URL url = new URL(baseUrl + "/api/chat");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setDoOutput(true);
            conn.setDoInput(true);
            conn.setConnectTimeout(10_000);   // 连接超时 10s
            conn.setReadTimeout(120_000);      // 读取超时 120s（推理时间）

            // 写入请求体
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
            }

            int status = conn.getResponseCode();
            if (status != 200) {
                String errBody = new String(conn.getErrorStream() != null
                        ? conn.getErrorStream().readAllBytes() : new byte[0], StandardCharsets.UTF_8);
                log.error("Ollama 返回错误: status={}, body={}", status, errBody);
                throw new IOException("Ollama 返回错误 " + status + ": " + errBody);
            }

            // 逐行读取流式响应
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty()) continue;
                    try {
                        JsonNode node = objectMapper.readTree(line);
                        JsonNode messageNode = node.get("message");
                        if (messageNode != null && messageNode.has("content")) {
                            String content = messageNode.get("content").asText();
                            if (!content.isEmpty()) {
                                fullContent.append(content);
                                safeSend(emitter, SseEmitter.event()
                                        .data("{\"content\":\"" + escapeJson(content) + "\"}"));
                            }
                        }
                        if (node.has("done") && node.get("done").asBoolean()) {
                            log.info("Ollama 流式完成: model={}, chars={}", model, fullContent.length());
                            break;
                        }
                    } catch (Exception e) {
                        log.debug("解析 Ollama 行跳过: {}", line);
                    }
                }
            }
        } catch (IOException e) {
            log.error("Ollama 流式调用失败: model={}, error={}", model, e.getMessage());
            throw e;
        } finally {
            if (conn != null) conn.disconnect();
        }

        return fullContent.toString();
    }

    /**
     * 调用 Ollama 模型（非流式）
     */
    public String generate(String model, List<Map<String, String>> context) {
        try {
            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", model);
            requestBody.put("stream", false);

            List<Map<String, Object>> messages = new ArrayList<>();
            for (Map<String, String> msg : context) {
                messages.add(Map.of(
                        "role", msg.get("role"),
                        "content", msg.get("content")
                ));
            }
            requestBody.put("messages", messages);
            requestBody.put("options", Map.of(
                    "temperature", 0.8,
                    "repeat_penalty", 1.15,
                    "num_predict", 4096
            ));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(requestBody), headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    baseUrl + "/api/chat",
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                JsonNode message = root.get("message");
                if (message != null && message.has("content")) {
                    return message.get("content").asText();
                }
            }
        } catch (Exception e) {
            log.error("Ollama 调用失败: model={}", model, e);
        }
        return null;
    }

    /**
     * 获取成人场景使用的模型
     */
    public String getAdultModel() {
        return adultModel;
    }

    /**
     * 获取 D&D 场景使用的模型
     */
    public String getDndModel() {
        return dndModel;
    }

    /**
     * 根据场景类型获取 System Prompt
     */
    public String getSceneSystemPrompt(String sceneType) {
        return switch (sceneType != null ? sceneType.toLowerCase() : "normal") {
            case "adult" -> ADULT_SCENE_PROMPT;
            case "emotional" -> EMOTIONAL_SCENE_PROMPT;
            case "dnd" -> DND_SCENE_PROMPT;
            default -> NORMAL_SCENE_PROMPT;
        };
    }

    /**
     * 根据模型类型推断场景
     */
    public String inferSceneType(String model) {
        if (model == null) return "normal";
        String lower = model.toLowerCase();
        // qwen2.5-1.5b-sex 用于成人/情感场景
        if (lower.contains("sex") || lower.contains("adult") || lower.contains("qwen")) {
            return "adult";
        }
        return "normal";
    }

    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
