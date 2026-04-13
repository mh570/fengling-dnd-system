package com.fengling.remote.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 远程终端服务 - 执行 CMD 命令并返回结果
 * 兼容中文输出（使用 GBK 编码读取 Windows CMD 输出）
 */
@Service
public class TerminalService {

    private static final Logger log = LoggerFactory.getLogger(TerminalService.class);

    /** 存储活跃的终端进程 */
    private final Map<String, Process> activeProcesses = new ConcurrentHashMap<>();

    /** 存储会话输出缓冲区 */
    private final Map<String, StringBuilder> sessionBuffers = new ConcurrentHashMap<>();

    /** 命令执行标记 - 用于识别命令输出边界 */
    private static final String CMD_MARKER_PREFIX = "___FL_END_";

    /** 命令执行超时时间（秒） */
    private static final int COMMAND_TIMEOUT = 30;

    /**
     * 执行单条命令并返回结果
     */
    public TerminalResult executeCommand(String command) {
        long startTime = System.currentTimeMillis();
        try {
            // 使用 cmd /c 执行命令
            ProcessBuilder pb = new ProcessBuilder("cmd", "/c", command);
            pb.environment().put("PYTHONIOENCODING", "utf-8");
            pb.redirectErrorStream(true);
            Process process = pb.start();

            // 使用 GBK 编码读取 Windows CMD 输出，兼容中文
            String output = readStream(process.getInputStream(), Charset.forName("GBK"));

            boolean finished = process.waitFor(COMMAND_TIMEOUT, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return new TerminalResult(output + "\n\n[超时] 命令执行超过 " + COMMAND_TIMEOUT + " 秒，已强制终止", false,
                        System.currentTimeMillis() - startTime);
            }

            int exitCode = process.exitValue();
            boolean success = exitCode == 0;
            if (!success && output.isEmpty()) {
                output = "命令执行失败，退出码: " + exitCode;
            }
            return new TerminalResult(output, success, System.currentTimeMillis() - startTime);

        } catch (IOException | InterruptedException e) {
            log.error("执行命令失败: {}", command, e);
            return new TerminalResult("执行错误: " + e.getMessage(), false,
                    System.currentTimeMillis() - startTime);
        }
    }

    /**
     * 创建交互式终端会话（使用 PowerShell，更好支持中文）
     */
    public String createSession() {
        String sessionId = "term_" + System.currentTimeMillis();
        try {
            // 使用 PowerShell，读取输出时用 GBK 编码（与 Windows 系统默认一致）
            ProcessBuilder pb = new ProcessBuilder("powershell", "-NoExit");
            pb.redirectErrorStream(true);
            Process process = pb.start();
            activeProcesses.put(sessionId, process);
            sessionBuffers.put(sessionId, new StringBuilder());

            // 启动输出读取线程，使用 GBK 编码读取（Windows 默认编码）
            Charset gbk = Charset.forName("GBK");
            Thread reader = new Thread(() -> {
                try {
                    BufferedReader reader2 = new BufferedReader(
                            new InputStreamReader(process.getInputStream(), gbk));
                    String line;
                    while ((line = reader2.readLine()) != null) {
                        StringBuilder buf = sessionBuffers.get(sessionId);
                        if (buf != null) {
                            buf.append(line).append("\n");
                        }
                    }
                } catch (IOException e) {
                    log.debug("[{}] 输出读取结束", sessionId);
                }
            }, "term-reader-" + sessionId);
            reader.setDaemon(true);
            reader.start();

            // 等待 PowerShell 初始化完成
            Thread.sleep(500);
            // 清除初始化输出
            StringBuilder buf = sessionBuffers.get(sessionId);
            if (buf != null) {
                buf.setLength(0);
            }

            return sessionId;
        } catch (IOException | InterruptedException e) {
            log.error("创建终端会话失败", e);
            throw new RuntimeException("创建终端会话失败: " + e.getMessage());
        }
    }

    /**
     * 在会话中执行命令
     */
    public TerminalResult executeInSession(String sessionId, String command) {
        Process process = activeProcesses.get(sessionId);
        if (process == null || !process.isAlive()) {
            activeProcesses.remove(sessionId);
            sessionBuffers.remove(sessionId);
            return new TerminalResult("终端会话已断开，请刷新页面", false, 0);
        }

        StringBuilder buf = sessionBuffers.get(sessionId);
        if (buf == null) {
            return new TerminalResult("终端会话缓冲区异常", false, 0);
        }

        long startTime = System.currentTimeMillis();
        try {
            // 清空之前的缓冲区
            buf.setLength(0);

            // 生成唯一标记
            String marker = CMD_MARKER_PREFIX + System.nanoTime();

            // 写入命令 + 标记（PowerShell 会先输出命令结果，再输出标记行）
            OutputStream os = process.getOutputStream();
            os.write((command + "\n").getBytes(StandardCharsets.UTF_8));
            os.write(("echo '" + marker + "'\n").getBytes(StandardCharsets.UTF_8));
            os.flush();

            // 轮询等待标记出现在输出中
            int maxWait = COMMAND_TIMEOUT * 1000;
            int waited = 0;
            int pollInterval = 50;
            while (waited < maxWait) {
                Thread.sleep(pollInterval);
                waited += pollInterval;

                String content = buf.toString();
                int markerIdx = content.indexOf(marker);
                if (markerIdx >= 0) {
                    // 找到标记，截取标记之前的输出
                    String output = content.substring(0, markerIdx).trim();
                    // 移除命令回显（PowerShell 会把输入的命令也输出一遍）
                    // 以及 echo 标记的那一行
                    String[] lines = output.split("\n");
                    StringBuilder cleaned = new StringBuilder();
                    for (String line : lines) {
                        String trimmed = line.trim();
                        // 跳过空行、命令回显、标记行
                        if (trimmed.isEmpty()) continue;
                        if (trimmed.equals(command) || trimmed.equals(command.trim())) continue;
                        if (trimmed.startsWith("echo '" + marker + "'") || trimmed.contains(marker)) continue;
                        // 跳过 PowerShell 提示符相关
                        if (trimmed.startsWith("PS ") && trimmed.endsWith(">")) continue;
                        cleaned.append(line).append("\n");
                    }
                    String result = cleaned.toString().trim();
                    buf.setLength(0);
                    return new TerminalResult(result, true, System.currentTimeMillis() - startTime);
                }
            }

            // 超时，返回已读取的内容
            String partial = buf.toString().trim();
            buf.setLength(0);
            return new TerminalResult(partial + "\n\n[超时] 命令执行超过 " + COMMAND_TIMEOUT + " 秒", false,
                    System.currentTimeMillis() - startTime);
        } catch (Exception e) {
            return new TerminalResult("执行错误: " + e.getMessage(), false,
                    System.currentTimeMillis() - startTime);
        }
    }

    /**
     * 关闭终端会话
     */
    public void closeSession(String sessionId) {
        Process process = activeProcesses.remove(sessionId);
        sessionBuffers.remove(sessionId);
        if (process != null && process.isAlive()) {
            process.destroyForcibly();
        }
    }

    /**
     * 读取输入流内容
     */
    private String readStream(InputStream is, Charset charset) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, charset))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString().trim();
    }

    /**
     * 终端执行结果
     */
    public static class TerminalResult {
        private String output;
        private boolean success;
        private long executionTime;

        public TerminalResult(String output, boolean success, long executionTime) {
            this.output = output;
            this.success = success;
            this.executionTime = executionTime;
        }

        public String getOutput() { return output; }
        public boolean isSuccess() { return success; }
        public long getExecutionTime() { return executionTime; }
    }
}
