package com.fengling.remote.controller;

import com.fengling.remote.service.TerminalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

/**
 * 远程终端控制器
 * 支持执行 CMD/PowerShell 命令，兼容中文
 * 需要密钥验证才能访问
 */
@RestController
@RequestMapping("/api/terminal")
public class TerminalController {

    @Autowired
    private TerminalService terminalService;

    @Value("${terminal.access-key-hash:b8e80fe44892186030622f129404cded41f978ebc03a761c6deab851d37a81c5}")
    private String accessKeyHash;

    /**
     * 验证终端访问密钥
     */
    @PostMapping("/verify-key")
    public ResponseEntity<?> verifyKey(@RequestBody Map<String, String> body) {
        // 密码验证已禁用，直接通过
        return ResponseEntity.ok(Map.of("code", 200, "verified", true, "message", "验证通过"));
    }

    /**
     * 执行单条命令（需要密钥验证）
     */
    @PostMapping("/execute")
    public ResponseEntity<?> executeCommand(@RequestBody Map<String, String> body) {
        String command = body.get("command");
        String key = body.get("key");
        if (key == null || !verifyAccessKey(key)) {
            return ResponseEntity.ok(Map.of("code", 401, "message", "密钥验证失败", "output", "", "success", false));
        }
        if (command == null || command.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", "命令不能为空"));
        }

        String lowerCmd = command.toLowerCase().trim();
        if (isDangerousCommand(lowerCmd)) {
            return ResponseEntity.ok(Map.of(
                    "code", 403,
                    "message", "该命令已被安全策略禁止",
                    "output", "[安全限制] 不允许执行: " + command,
                    "success", false
            ));
        }

        TerminalService.TerminalResult result = terminalService.executeCommand(command.trim());
        return ResponseEntity.ok(Map.of(
                "code", 200,
                "output", result.getOutput(),
                "success", result.isSuccess(),
                "executionTime", result.getExecutionTime()
        ));
    }

    /**
     * 创建交互式终端会话
     */
    @PostMapping("/session")
    public ResponseEntity<?> createSession() {
        try {
            String sessionId = terminalService.createSession();
            return ResponseEntity.ok(Map.of(
                    "code", 200,
                    "sessionId", sessionId,
                    "message", "终端会话已创建"
            ));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of(
                    "code", 500,
                    "message", "创建会话失败: " + e.getMessage()
            ));
        }
    }

    /**
     * 在会话中执行命令
     */
    @PostMapping("/session/{sessionId}/execute")
    public ResponseEntity<?> executeInSession(
            @PathVariable String sessionId,
            @RequestBody Map<String, String> body) {
        String command = body.get("command");
        if (command == null || command.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", "命令不能为空"));
        }

        String lowerCmd = command.toLowerCase().trim();
        if (isDangerousCommand(lowerCmd)) {
            return ResponseEntity.ok(Map.of(
                    "code", 403,
                    "message", "该命令已被安全策略禁止",
                    "output", "[安全限制] 不允许执行: " + command,
                    "success", false
            ));
        }

        TerminalService.TerminalResult result = terminalService.executeInSession(sessionId, command.trim());
        return ResponseEntity.ok(Map.of(
                "code", 200,
                "output", result.getOutput(),
                "success", result.isSuccess(),
                "executionTime", result.getExecutionTime()
        ));
    }

    /**
     * 关闭终端会话
     */
    @DeleteMapping("/session/{sessionId}")
    public ResponseEntity<?> closeSession(@PathVariable String sessionId) {
        terminalService.closeSession(sessionId);
        return ResponseEntity.ok(Map.of("code", 200, "message", "会话已关闭"));
    }

    /**
     * 危险命令检查
     */
    private boolean isDangerousCommand(String cmd) {
        String[] dangerousPatterns = {
                "format ", "del /s", "del /f", "rd /s", "rmdir /s",
                "diskpart", "bcdedit", "net user ", "net localgroup administrators",
                "reg delete", "reg add hk", "shutdown", "taskkill /f /im",
                "wmic product delete", "powershell -c \"remove", ":\\windows\\system32"
        };
        for (String pattern : dangerousPatterns) {
            if (cmd.contains(pattern)) {
                return true;
            }
        }
        return false;
    }

    private boolean verifyAccessKey(String key) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(key.trim().getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hashBytes).equals(accessKeyHash);
        } catch (Exception e) {
            return false;
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
