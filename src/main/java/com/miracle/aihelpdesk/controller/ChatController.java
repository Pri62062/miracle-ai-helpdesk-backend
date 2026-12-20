
package com.miracle.aihelpdesk.controller;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.miracle.aihelpdesk.dto.ChatMessageResponse;
import com.miracle.aihelpdesk.entity.User;
import com.miracle.aihelpdesk.service.ChatService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    // Send message with optional attachments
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

    // Get conversation messages
    @GetMapping("/{conversationId}")
    public ResponseEntity<List<ChatMessageResponse>> getConversationMessages(
            @PathVariable Long conversationId,
            @AuthenticationPrincipal User user) {

        List<ChatMessageResponse> messages =
                chatService.getConversationMessages(
                        conversationId,
                        user.getId()
                )
                .stream()
                .map(ChatMessageResponse::from)
                .toList();

        return ResponseEntity.ok(messages);
    }

    // Retrieve uploaded attachment securely
    @GetMapping("/attachments/{messageId}/{index}")
    public ResponseEntity<byte[]> getAttachment(
            @PathVariable Long messageId,
            @PathVariable Integer index,
            @AuthenticationPrincipal User user) {

        ChatService.AttachmentFile attachment =
                chatService.getAttachment(
                        messageId,
                        index,
                        user.getId()
                );

        MediaType mediaType;

        try {
            mediaType = MediaType.parseMediaType(
                    attachment.contentType()
            );
        } catch (IllegalArgumentException exception) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(mediaType);

        headers.setContentDisposition(
                ContentDisposition.inline()
                        .filename(attachment.fileName())
                        .build()
        );

        headers.setCacheControl(CacheControl.noStore());

        headers.set("X-Content-Type-Options", "nosniff");

        return ResponseEntity.ok()
                .headers(headers)
                .body(attachment.fileData());
    }
}
