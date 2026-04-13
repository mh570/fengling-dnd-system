package com.fengling.remote.config;

import com.fengling.remote.service.MusicManagementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MusicInitRunner implements CommandLineRunner {

    private final MusicManagementService musicManagementService;

    @Override
    public void run(String... args) {
        log.info("初始化音乐文件夹...");
        musicManagementService.initDefaultFolders();
        log.info("音乐文件夹初始化完成");
    }
}