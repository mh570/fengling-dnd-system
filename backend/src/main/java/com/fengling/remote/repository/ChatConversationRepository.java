package com.fengling.remote.repository;

import com.fengling.remote.entity.ChatConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatConversationRepository extends JpaRepository<ChatConversation, Long> {

    Optional<ChatConversation> findByConversationId(String conversationId);

    List<ChatConversation> findByUsernameOrderByUpdatedAtDesc(String username);

    boolean existsByConversationId(String conversationId);
}
