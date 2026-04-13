package com.fengling.remote.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * 静态资源配置 - 映射 resources 目录供前端访问头像和图片
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 头像和图片资源，使用 Paths.get 正确拼接路径（避免 Windows 混用反斜杠/正斜杠）
        String resourcesPath = Paths.get(System.getProperty("user.dir"), "resources").toUri().toString();
        registry.addResourceHandler("/resources/**")
                .addResourceLocations(resourcesPath);
    }
}
