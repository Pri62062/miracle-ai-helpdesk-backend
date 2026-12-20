package com.miracle.aihelpdesk.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.miracle.aihelpdesk.dto.ConversationResponse;
import com.miracle.aihelpdesk.entity.Conversation;
import com.miracle.aihelpdesk.entity.User;
import com.miracle.aihelpdesk.service.ConversationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/conversations")
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService conversationService;

    // Create a new conversation for the logged-in user
    @PostMapping
    public ResponseEntity<ConversationResponse> createConversation(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "New Conversation") String title) {

        Conversation conversation =
                conversationService.createConversation(user, title);

        return ResponseEntity.ok(ConversationResponse.from(conversation));
    }

    // Get only the logged-in user's conversations
    @GetMapping
    public ResponseEntity<List<ConversationResponse>> getUserConversations(
            @AuthenticationPrincipal User user) {

        List<ConversationResponse> conversations =
                conversationService.getUserConversations(user.getId())
                        .stream()
                        .map(ConversationResponse::from)
                        .toList();

        return ResponseEntity.ok(conversations);
    }

    // Get a particular conversation belonging to the logged-in user
    @GetMapping("/{conversationId}")
    public ResponseEntity<ConversationResponse> getConversation(
            @PathVariable Long conversationId,
            @AuthenticationPrincipal User user) {

        Conversation conversation =
                conversationService.getConversation(
                        conversationId, user.getId());

        return ResponseEntity.ok(ConversationResponse.from(conversation));
    }

    // Delete a conversation belonging to the logged-in user
    @DeleteMapping("/{conversationId}")
    public ResponseEntity<String> deleteConversation(
            @PathVariable Long conversationId,
            @AuthenticationPrincipal User user) {

        conversationService.deleteConversation(
                conversationId, user.getId());

        return ResponseEntity.ok(
                "Conversation deleted successfully");
    }
}