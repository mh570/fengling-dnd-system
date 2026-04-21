package com.fengling.remote.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * D&D 5e API 客户端
 * 用于从 dnd5eapi.co 获取数据
 */
@Slf4j
@Component
public class DndApiClient {

    @Value("${dnd.api.base-url:https://www.dnd5eapi.co/api/2014}")
    private String baseUrl;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public DndApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 获取物品列表
     */
    public List<JsonNode> fetchEquipmentList() throws IOException, InterruptedException {
        log.info("Fetching equipment list from D&D 5e API...");
        JsonNode response = fetchJson("/equipment");
        return extractResults(response);
    }

    /**
     * 获取物品详情
     */
    public JsonNode fetchEquipmentDetail(String index) throws IOException, InterruptedException {
        return fetchJson("/equipment/" + index);
    }

    /**
     * 获取职业列表
     */
    public List<JsonNode> fetchClassesList() throws IOException, InterruptedException {
        log.info("Fetching classes list from D&D 5e API...");
        JsonNode response = fetchJson("/classes");
        return extractResults(response);
    }

    /**
     * 获取职业详情
     */
    public JsonNode fetchClassDetail(String index) throws IOException, InterruptedException {
        return fetchJson("/classes/" + index);
    }

    /**
     * 获取职业等级数据
     */
    public JsonNode fetchClassLevel(String classIndex, int level) throws IOException, InterruptedException {
        return fetchJson("/classes/" + classIndex + "/levels/" + level);
    }

    /**
     * 获取特性详情
     */
    public JsonNode fetchFeatureDetail(String index) throws IOException, InterruptedException {
        return fetchJson("/features/" + index);
    }

    /**
     * 发送HTTP GET请求
     */
    private JsonNode fetchJson(String endpoint) throws IOException, InterruptedException {
        String url = baseUrl + endpoint;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException("HTTP " + response.statusCode() + " for " + url);
        }

        return objectMapper.readTree(response.body());
    }

    /**
     * 提取results数组
     */
    private List<JsonNode> extractResults(JsonNode response) {
        List<JsonNode> results = new ArrayList<>();
        JsonNode resultsNode = response.get("results");
        if (resultsNode != null && resultsNode.isArray()) {
            for (JsonNode node : resultsNode) {
                results.add(node);
            }
        }
        return results;
    }
}
