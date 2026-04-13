package com.fengling.remote.config;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Stable Diffusion WebUI 配置
 */
@Data
@Slf4j
@Component
@ConfigurationProperties(prefix = "sd")
public class SdWebUiConfig {

    private boolean enabled = true;
    private String baseUrl = "http://127.0.0.1:7860";
    private String model = "YaguruMagiku-v3.1";
    private int width = 1200;
    private int height = 800;
    private int steps = 30;
    private double cfgScale = 7.0;
    private String sampler = "Euler a";

    /**
     * 生成地图图片
     * @param prompt 正面提示词
     * @param negativePrompt 负面提示词
     * @return 生成的图片URL或Base64
     */
    public String generateImage(String prompt, String negativePrompt) {
        if (!enabled) {
            log.warn("SD WebUI 未启用，返回占位图片");
            return "https://via.placeholder.com/" + width + "x" + height + "/1a1a2e/4a4a6a?text=Dungeon+Map";
        }

        try {
            return callSdWebUiApi(prompt, negativePrompt);
        } catch (Exception e) {
            log.error("SD WebUI 生成图片失败: {}", e.getMessage());
            return "https://via.placeholder.com/" + width + "x" + height + "/1a1a2e/4a4a6a?text=Dungeon+Map+Error";
        }
    }

    private String callSdWebUiApi(String prompt, String negativePrompt) throws Exception {
        // 导入需要的类
        org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
        
        java.util.Map<String, Object> requestBody = new java.util.HashMap<>();
        requestBody.put("prompt", prompt);
        requestBody.put("negative_prompt", negativePrompt);
        requestBody.put("width", width);
        requestBody.put("height", height);
        requestBody.put("steps", steps);
        requestBody.put("cfg_scale", cfgScale);
        requestBody.put("sampler_name", sampler);
        requestBody.put("save_images", false);
        requestBody.put("do_not_save_grid", true);
        requestBody.put("do_not_save_samples", true);

        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);

        org.springframework.http.HttpEntity<java.util.Map<String, Object>> request = 
            new org.springframework.http.HttpEntity<>(requestBody, headers);

        String url = baseUrl + "/sdapi/v1/txt2img";
        log.info("调用 SD WebUI API: {}", url);

        org.springframework.http.ResponseEntity<String> response = 
            restTemplate.exchange(url, org.springframework.http.HttpMethod.POST, request, String.class);

        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode root = mapper.readTree(response.getBody());
            
            if (root.has("images") && root.get("images").isArray() && root.get("images").size() > 0) {
                String base64Image = root.get("images").get(0).asText();
                // 保存到本地或OSS，返回URL
                return saveImageAndGetUrl(base64Image);
            }
        }
        
        throw new RuntimeException("SD WebUI API 调用失败");
    }

    private String saveImageAndGetUrl(String base64Image) {
        try {
            // 解码 Base64
            byte[] imageBytes = java.util.Base64.getDecoder().decode(base64Image);
            
            // 生成文件名
            String filename = "map_" + System.currentTimeMillis() + ".png";
            
            // 保存到后端 resources/maps 目录
            String savePath = System.getProperty("user.dir") + "/resources/maps/";
            java.io.File dir = new java.io.File(savePath);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            
            java.io.File imageFile = new java.io.File(savePath + filename);
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(imageFile)) {
                fos.write(imageBytes);
            }
            
            // 返回相对路径（前端会通过 /resources/maps/xxx.png 访问）
            String imageUrl = "/resources/maps/" + filename;
            log.info("地图图片已保存: {}", imageUrl);
            return imageUrl;
            
        } catch (Exception e) {
            log.error("保存地图图片失败: {}", e.getMessage());
            throw new RuntimeException("保存图片失败");
        }
    }
}
