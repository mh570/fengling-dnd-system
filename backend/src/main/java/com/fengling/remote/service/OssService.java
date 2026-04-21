package com.fengling.remote.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class OssService {

    @Value("${aliyun.oss.endpoint:}")
    private String endpoint;

    @Value("${aliyun.oss.access-key-id:}")
    private String accessKeyId;

    @Value("${aliyun.oss.access-key-secret:}")
    private String accessKeySecret;

    @Value("${aliyun.oss.bucket-name:}")
    private String bucketName;

    @Value("${aliyun.oss.dir:avatar/}")
    private String baseDir;

    private OSS ossClient;

    private boolean isConfigured() {
        return endpoint != null && !endpoint.isEmpty()
            && accessKeyId != null && !accessKeyId.isEmpty()
            && accessKeySecret != null && !accessKeySecret.isEmpty()
            && bucketName != null && !bucketName.isEmpty();
    }

    private OSS getClient() {
        if (!isConfigured()) {
            throw new IllegalStateException("OSS 未配置，请先配置 aliyun.oss 相关参数");
        }
        if (ossClient == null) {
            ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
        }
        return ossClient;
    }

    @PreDestroy
    public void destroy() {
        if (ossClient != null) {
            ossClient.shutdown();
        }
    }

    /**
     * 上传文件到阿里云 OSS
     * @param file 上传的文件
     * @return Map 包含 url 和 name
     */
    public Map<String, String> uploadFile(MultipartFile file) {
        if (!isConfigured()) {
            throw new RuntimeException("OSS 未配置，无法上传文件");
        }
        try {
            String originalFilename = file.getOriginalFilename();
            String ext = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                ext = originalFilename.substring(originalFilename.lastIndexOf("."));
            }

            // 按日期分目录: avatar/2026/04/16/uuid.ext
            String datePath = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
            String objectKey = baseDir + datePath + "/" + fileName;

            InputStream inputStream = file.getInputStream();
            getClient().putObject(bucketName, objectKey, inputStream);
            inputStream.close();

            // 构造访问 URL
            String url = "https://" + bucketName + "." + endpoint + "/" + objectKey;

            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            result.put("name", originalFilename != null ? originalFilename : fileName);
            log.info("文件上传成功: {}", url);
            return result;
        } catch (Exception e) {
            log.error("文件上传失败", e);
            throw new RuntimeException("文件上传失败: " + e.getMessage());
        }
    }
}
