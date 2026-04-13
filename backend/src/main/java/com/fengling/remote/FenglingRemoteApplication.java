package com.fengling.remote;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FenglingRemoteApplication {
    public static void main(String[] args) {
        SpringApplication.run(FenglingRemoteApplication.class, args);
    }
}
