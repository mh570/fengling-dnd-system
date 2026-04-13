package com.fengling.remote.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;

import java.time.LocalDateTime;

/**
 * 聊天消息 ES 文档（用于全文检索）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "chat_messages")
@Setting(shards = 1, replicas = 0)
public class ChatMessageDocument {

    @Id
    private String id;

    /** 所属对话ID */
    @Field(type = FieldType.Keyword)
    private String conversationId;

    /** 消息角色 */
    @Field(type = FieldType.Keyword)
    private String role;

    /** 消息内容（使用 ik_max_word 分词器进行中文分词） */
    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String content;

    /** 所属用户 */
    @Field(type = FieldType.Keyword)
    private String username;

    /** 创建时间 */
    @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second_millis)
    private LocalDateTime createdAt;
}
