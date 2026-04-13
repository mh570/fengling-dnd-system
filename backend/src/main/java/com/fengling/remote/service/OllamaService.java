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

    @Value("${ollama.adult-model:dolphin-mistral}")
    private String adultModel;

    @Value("${ollama.dnd-model:hermes3}")
    private String dndModel;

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
     * 调用 Ollama 模型生成回复（真正流式，HttpURLConnection 逐行读取）
     */
    public String generateStream(String model, List<Map<String, String>> context, SseEmitter emitter) throws IOException {
        StringBuilder fullContent = new StringBuilder();

        // 构建请求体
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("stream", true);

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
                "num_predict", 2048
        ));

        String jsonBody = objectMapper.writeValueAsString(requestBody);
        log.info("Ollama 流式请求: model={}, url={}/api/chat", model, baseUrl);

        // 先发送模型名称事件，让前端知道当前使用的是哪个模型
        try {
            emitter.send(SseEmitter.event().data("{\"model\":\"" + model + "\"}"));
        } catch (IOException e) {
            log.warn("发送模型名称失败: {}", e.getMessage());
        }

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
                                emitter.send(SseEmitter.event()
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

    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
