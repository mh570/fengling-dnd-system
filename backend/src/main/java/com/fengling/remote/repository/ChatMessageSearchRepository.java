package com.fengling.remote.repository;

import com.fengling.remote.document.ChatMessageDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

import java.util.List;

// ES 自动配置已排除，此接口暂不生效
public interface ChatMessageSearchRepository extends ElasticsearchRepository<ChatMessageDocument, String> {

    /** 全文搜索聊天内容 */
    List<ChatMessageDocument> findByContentAndUsername(String content, String username);

    List<ChatMessageDocument> findByContent(String content);

    List<ChatMessageDocument> findByConversationId(String conversationId);
}
