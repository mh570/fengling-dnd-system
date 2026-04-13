package com.fengling.remote.entity;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 聊天请求实体
 */
@Data
public class ChatRequest {

    @NotBlank(message = "消息内容不能为空")
    private String message;

    @NotBlank(message = "对话ID不能为空")
    private String conversationId;

    /** AI 模型提供商，如 deepseek、qwen、glm 等，为空则使用默认 */
    private String provider;
}
