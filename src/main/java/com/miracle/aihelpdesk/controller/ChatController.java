
package com.miracle.aihelpdesk.controller;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.miracle.aihelpdesk.entity.ChatMessage;
import com.miracle.aihelpdesk.entity.User;
import com.miracle.aihelpdesk.service.ChatService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    // Send a message with optional file attachments
    @PostMapping(
            value = "/{conversationId}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<String> sendMessage(
            @PathVariable Long conversationId,
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "gemini-3.5-flash-lite")
            String modelName,
            @RequestParam(required = false)
            String message,
            @RequestPart(value = "files", required = false)
            List<MultipartFile> files) {

        boolean hasMessage =
                message != null && !message.isBlank();

        boolean hasFiles =
                files != null &&
                files.stream().anyMatch(file ->
                        file != null && !file.isEmpty()
                );

        if (!hasMessage && !hasFiles) {
            return ResponseEntity.badRequest()
                    .body("Please provide a message or an attachment.");
        }

        String response = chatService.sendMessage(
                conversationId,
                user.getId(),
                message,
                files,
                modelName
        );

        return ResponseEntity.ok(response);
    }

    // Get messages only from the logged-in user's conversation
    @GetMapping("/{conversationId}")
    public ResponseEntity<List<ChatMessage>> getConversationMessages(
            @PathVariable Long conversationId,
            @AuthenticationPrincipal User user) {

        List<ChatMessage> messages =
                chatService.getConversationMessages(
                        conversationId,
                        user.getId()
                );

        return ResponseEntity.ok(messages);
    }
}
