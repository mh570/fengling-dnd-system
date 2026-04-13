package com.fengling.remote.repository;

import com.fengling.remote.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByConversationIdOrderByCreatedAtAsc(String conversationId);

    List<ChatMessage> findByConversationIdAndUsernameOrderByCreatedAtAsc(String conversationId, String username);

    long countByConversationId(String conversationId);
}
