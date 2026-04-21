package com.fengling.remote.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.filter.CharacterEncodingFilter;

import java.nio.file.Paths;

/**
 * 静态资源配置 - 映射 resources 目录供前端访问头像和图片
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private ApiLoggingInterceptor apiLoggingInterceptor;

    /**
     * 配置字符编码过滤器 - 解决中文乱码问题
     */
    @Bean
    public CharacterEncodingFilter characterEncodingFilter() {
        CharacterEncodingFilter filter = new CharacterEncodingFilter();
        filter.setEncoding("UTF-8");
        filter.setForceEncoding(true);
        filter.setForceRequestEncoding(true);
        filter.setForceResponseEncoding(true);
        return filter;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 直接指定 resources 目录路径
        String resourcesPath = "file:C:/Users/mh570/Desktop/fengling/backend/resources/";
        registry.addResourceHandler("/resources/**")
                .addResourceLocations(resourcesPath);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注册 API 日志拦截器，拦截所有 /api/* 请求
        registry.addInterceptor(apiLoggingInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/**"); // 排除登录认证接口
    }
}
