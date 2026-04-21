package com.fengling.remote.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 更新场景模型配置请求
 */
@Data
public class UpdateSceneModelRequest {

    @NotBlank(message = "场景类型不能为空")
    private String sceneType;

    @NotBlank(message = "模型provider不能为空")
    private String providerKey;

    /**
     * 可选：自定义模型名称
     */
    private String modelName;

    /**
     * 是否启用
     */
    private Boolean isActive;


    //测试测试
}
