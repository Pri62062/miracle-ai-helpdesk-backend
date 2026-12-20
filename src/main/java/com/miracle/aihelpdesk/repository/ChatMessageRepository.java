
package com.miracle.aihelpdesk.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.miracle.aihelpdesk.entity.ChatMessage;

@Repository
public interface ChatMessageRepository
        extends JpaRepository<ChatMessage, Long> {

    // Fetch messages along with attachments
    @EntityGraph(attributePaths = "attachments")
    List<ChatMessage> findAllByConversationIdOrderByCreatedAtAsc(
            Long conversationId
    );

    // Delete all messages of a conversation
    void deleteAllByConversationId(Long conversationId);

    // Count messages belonging to a conversation
    long countByConversationId(Long conversationId);
}
