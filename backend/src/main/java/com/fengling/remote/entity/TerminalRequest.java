package com.fengling.remote.entity;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 终端命令请求
 */
@Data
public class TerminalRequest {

    @NotBlank(message = "命令不能为空")
    private String command;

    /** 工作目录（可选） */
    private String workingDir;

    /** 超时时间（毫秒），默认 30 秒 */
    private Long timeout = 30000L;
}
