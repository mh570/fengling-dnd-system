package com.fengling.remote.service;

/**
 * 角色Prompt来源接口
 * 
 * 统一 DndCharacter 和 EmotionalCharacter 的 Prompt 生成逻辑
 * 消除两个实体之间的重复代码
 * 
 * @author 凌
 */
public interface CharacterPromptSource {

    /**
     * 获取角色ID
     */
    String getCharacterId();

    /**
     * 获取角色名称
     */
    String getName();

    /**
     * 获取头像URL
     */
    String getAvatar();

    /**
     * 获取角色类型 (DM/NPC/PLAYER)
     */
    String getType();

    /**
     * 获取外貌描述
     */
    String getAppearance();

    /**
     * 获取性格描述
     */
    String getPersonality();

    /**
     * 获取说话风格
     */
    String getSpeakingStyle();

    /**
     * 获取背景故事
     */
    String getBackground();

    /**
     * 获取系统提示词
     */
    String getSystemPrompt();

    /**
     * 获取打招呼消息
     */
    String getGreetingMessage();

    /**
     * 获取来源 (PRESET/USER)
     */
    String getSource();

    /**
     * 获取分类
     */
    String getCategory();

    /**
     * 是否启用
     */
    Boolean getIsActive();

    /**
     * 获取创建者
     */
    String getCreatedBy();

    /**
     * 构建完整Prompt（默认实现）
     */
    default String buildPrompt() {
        StringBuilder sb = new StringBuilder();
        sb.append("你是").append(getName()).append("。\n\n");

        if (getAppearance() != null && !getAppearance().isBlank()) {
            sb.append("【外貌】\n").append(getAppearance()).append("\n");
        }

        if (getPersonality() != null && !getPersonality().isBlank()) {
            sb.append("【性格】\n").append(getPersonality()).append("\n");
        }

        if (getBackground() != null && !getBackground().isBlank()) {
            sb.append("【背景】\n").append(getBackground()).append("\n");
        }

        if (getSpeakingStyle() != null && !getSpeakingStyle().isBlank()) {
            sb.append("【说话风格】\n").append(getSpeakingStyle()).append("\n");
        }

        if (getSystemPrompt() != null && !getSystemPrompt().isBlank()) {
            sb.append("\n【系统设定】\n").append(getSystemPrompt()).append("\n");
        }

        return sb.toString();
    }
}
