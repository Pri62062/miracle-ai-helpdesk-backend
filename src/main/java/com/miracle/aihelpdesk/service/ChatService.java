
package com.miracle.aihelpdesk.service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.ai.content.Media;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.multipart.MultipartFile;

import com.miracle.aihelpdesk.ai.AssistantService;
import com.miracle.aihelpdesk.entity.ChatMessage;
import com.miracle.aihelpdesk.entity.Conversation;
import com.miracle.aihelpdesk.repository.ChatMessageRepository;
import com.miracle.aihelpdesk.repository.ConversationRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;

    private final ConversationRepository conversationRepository;

    private final ConversationService conversationService;

    private final AssistantService assistantService;

    private final DocumentExtractorService documentExtractorService;

    // Send message to AI
    @Transactional
    public String sendMessage(
            Long conversationId,
            Long userId,
            String userMessage,
            List<MultipartFile> files,
            String modelName) {

        // Verify conversation ownership
        Conversation conversation =
                conversationService.getConversation(
                        conversationId,
                        userId
                );

        boolean isFirstMessage =
                chatMessageRepository.countByConversationId(conversationId) == 0;

        String text = userMessage == null
                ? ""
                : userMessage.trim();

        if (text.isEmpty() && (files == null || files.isEmpty())) {
            throw new IllegalArgumentException(
                    "Please provide a message or an attachment."
            );
        }

        // Store extracted PDF and Excel text
        StringBuilder documentContext = new StringBuilder();

        // Store multiple image media
        List<Media> mediaList = new ArrayList<>();

        // Store uploaded filenames for chat history
        List<String> attachmentNames = new ArrayList<>();

        if (files != null) {

            for (MultipartFile file : files) {

                if (file == null || file.isEmpty()) {
                    continue;
                }

                String fileName = file.getOriginalFilename();

                if (fileName == null || fileName.isBlank()) {
                    throw new IllegalArgumentException(
                            "Uploaded file must have a valid name."
                    );
                }

                // Maximum 10 MB per file
                if (file.getSize() > 10 * 1024 * 1024) {
                    throw new IllegalArgumentException(
                            "Each file must not exceed 10 MB: " + fileName
                    );
                }

                String extension = getFileExtension(fileName);

                try {

                    switch (extension) {

                        // PDF and Excel processing
                        case "pdf":
                        case "xlsx":
                        case "xls":

                            String extractedText =
                                    documentExtractorService.extractText(file);

                            documentContext
                                    .append("\n\n========== ")
                                    .append(fileName)
                                    .append(" ==========\n")
                                    .append(extractedText);

                            attachmentNames.add(fileName);

                            break;

                        // Image processing
                        case "png":
                        case "jpg":
                        case "jpeg":

                            String contentType = file.getContentType();

                            if (contentType == null ||
                                    !(contentType.equals("image/png")
                                    || contentType.equals("image/jpeg"))) {

                                throw new IllegalArgumentException(
                                        "Invalid image format: " + fileName
                                );
                            }

                            Media imageMedia = Media.builder()
                                    .mimeType(
                                            MimeTypeUtils.parseMimeType(contentType)
                                    )
                                    .data(file.getBytes())
                                    .build();

                            mediaList.add(imageMedia);

                            attachmentNames.add(fileName);

                            break;

                        default:

                            throw new IllegalArgumentException(
                                    "Unsupported file format: " + fileName
                            );
                    }

                } catch (IOException e) {

                    throw new IllegalStateException(
                            "Unable to process file: " + fileName,
                            e
                    );
                }
            }
        }

        // Prepare user message for chat history
        StringBuilder messageContent = new StringBuilder(text);

        if (!attachmentNames.isEmpty()) {

            messageContent.append("\n\n[Attachments: ")
                    .append(String.join(", ", attachmentNames))
                    .append("]");
        }

        // Save user message
        saveMessage(
                conversation,
                "USER",
                messageContent.toString()
        );

        Long employeeId = conversation.getUser().getId();

        // Send text, documents and images to Gemini
        String aiResponse = assistantService.chat(
                conversationId.toString(),
                text,
                employeeId,
                modelName,
                documentContext.toString(),
                mediaList
        );

        // Save AI response
        saveMessage(
                conversation,
                "ASSISTANT",
                aiResponse
        );

        // Generate title for first message
        if (isFirstMessage) {

            String titleSource = text.isEmpty()
                    ? (attachmentNames.isEmpty()
                            ? "New conversation"
                            : String.join(", ", attachmentNames))
                    : text;

            String title = generateConversationTitle(titleSource);

            conversationService.updateConversationTitle(
                    conversationId,
                    userId,
                    title
            );
        }

        return aiResponse;
    }

    // Get file extension
    private String getFileExtension(String fileName) {

        int lastDot = fileName.lastIndexOf('.');

        if (lastDot == -1 || lastDot == fileName.length() - 1) {

            throw new IllegalArgumentException(
                    "File must have a valid extension: " + fileName
            );
        }

        return fileName.substring(lastDot + 1)
                .toLowerCase(Locale.ROOT);
    }

    // Generate conversation title
    private String generateConversationTitle(String userMessage) {

        String title = userMessage.trim();

        if (title.length() > 50) {
            title = title.substring(0, 47) + "...";
        }

        return title;
    }

    // Save chat message
    @Transactional
    public ChatMessage saveMessage(
            Conversation conversation,
            String role,
            String content) {

        ChatMessage message = new ChatMessage();

        message.setConversation(conversation);
        message.setRole(role);
        message.setContent(content);

        ChatMessage savedMessage =
                chatMessageRepository.save(message);

        conversation.setUpdatedAt(LocalDateTime.now());

        conversationRepository.save(conversation);

        return savedMessage;
    }

    // Get conversation messages only after ownership verification
    public List<ChatMessage> getConversationMessages(
            Long conversationId,
            Long userId) {

        conversationService.getConversation(
                conversationId,
                userId
        );

        return chatMessageRepository
                .findAllByConversationIdOrderByCreatedAtAsc(conversationId);
    }
}
