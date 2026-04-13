package com.fengling.remote.config;

import com.fengling.remote.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * 应用启动时初始化数据
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitConfig implements CommandLineRunner {

    private final AuthService authService;

    @Override
    public void run(String... args) {
        authService.initAdminUser();
        log.info("数据初始化完成");
    }
}
