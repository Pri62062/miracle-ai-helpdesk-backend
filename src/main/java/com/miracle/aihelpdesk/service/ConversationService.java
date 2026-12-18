
package com.miracle.aihelpdesk.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.miracle.aihelpdesk.entity.Conversation;
import com.miracle.aihelpdesk.entity.User;
import com.miracle.aihelpdesk.exception.ResourceNotFoundException;
import com.miracle.aihelpdesk.repository.ChatMessageRepository;
import com.miracle.aihelpdesk.repository.ConversationRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ConversationService {

    private final ConversationRepository conversationRepository;

    private final ChatMessageRepository chatMessageRepository;

    // Create new conversation
    @Transactional
    public Conversation createConversation(User user, String title) {

        Conversation conversation = new Conversation();

        conversation.setUser(user);
        conversation.setTitle(title);

        return conversationRepository.save(conversation);
    }

    // Get all conversations of logged-in employee
    public List<Conversation> getUserConversations(Long userId) {

        return conversationRepository
                .findAllByUserIdOrderByUpdatedAtDesc(userId);
    }

    // Get a specific conversation
    public Conversation getConversation(Long conversationId, Long userId) {

        return conversationRepository
                .findByIdAndUserId(conversationId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Conversation not found with ID: "
                                        + conversationId
                        )
                );
    }

    // Delete conversation and its messages
    @Transactional
    public void deleteConversation(Long conversationId, Long userId) {

        Conversation conversation = getConversation(
                conversationId,
                userId
        );

        // Delete associated chat messages first
        chatMessageRepository.deleteAllByConversationId(conversationId);

        // Delete conversation
        conversationRepository.delete(conversation);
    }
 // Update conversation title
    @Transactional
    public Conversation updateConversationTitle(
            Long conversationId,
            Long userId,
            String title
    ) {

        Conversation conversation = getConversation(
                conversationId,
                userId
        );

        conversation.setTitle(title);

        return conversationRepository.save(conversation);
    }
}
