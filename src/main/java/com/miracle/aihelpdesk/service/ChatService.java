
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
import com.miracle.aihelpdesk.entity.ChatMessage.AttachmentData;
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

    // Attachment response data
    public record AttachmentFile(
            String fileName,
            String contentType,
            byte[] fileData
    ) {
    }

    // Send message with attachments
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

        StringBuilder documentContext = new StringBuilder();

        List<Media> mediaList = new ArrayList<>();

        List<String> attachmentNames = new ArrayList<>();

        List<AttachmentData> storedAttachments = new ArrayList<>();

        // Process uploaded files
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

                    byte[] fileBytes = file.getBytes();

                    String contentType = file.getContentType();

                    if (contentType == null || contentType.isBlank()) {
                        contentType = getDefaultContentType(extension);
                    }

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

                            break;

                        // Image processing
                        case "png":
                        case "jpg":
                        case "jpeg":

                            if (!contentType.equals("image/png")
                                    && !contentType.equals("image/jpeg")) {

                                throw new IllegalArgumentException(
                                        "Invalid image format: " + fileName
                                );
                            }

                            Media imageMedia = Media.builder()
                                    .mimeType(
                                            MimeTypeUtils.parseMimeType(contentType)
                                    )
                                    .data(fileBytes)
                                    .build();

                            mediaList.add(imageMedia);

                            break;

                        default:

                            throw new IllegalArgumentException(
                                    "Unsupported file format: " + fileName
                            );
                    }

                    // Store file in PostgreSQL
                    AttachmentData attachment = new AttachmentData();

                    attachment.setFileName(fileName);
                    attachment.setContentType(contentType);
                    attachment.setFileSize(file.getSize());
                    attachment.setFileData(fileBytes);

                    storedAttachments.add(attachment);

                    attachmentNames.add(fileName);

                } catch (IOException e) {

                    throw new IllegalStateException(
                            "Unable to process file: " + fileName,
                            e
                    );
                }
            }
        }

        // Prepare user message
        StringBuilder messageContent = new StringBuilder(text);

        if (!attachmentNames.isEmpty()) {

            messageContent
                    .append("\n\n[Attachments: ")
                    .append(String.join(", ", attachmentNames))
                    .append("]");
        }

        // Save user message and attachments
        ChatMessage userChatMessage = new ChatMessage();

        userChatMessage.setConversation(conversation);
        userChatMessage.setRole("USER");
        userChatMessage.setContent(messageContent.toString());

        userChatMessage.getAttachments().addAll(storedAttachments);

        chatMessageRepository.save(userChatMessage);

        conversation.setUpdatedAt(LocalDateTime.now());

        conversationRepository.save(conversation);

        Long employeeId = conversation.getUser().getId();

        // Send message to Gemini
        String aiResponse = assistantService.chat(
                conversationId.toString(),
                text,
                employeeId,
                modelName,
                documentContext.toString(),
                mediaList
        );

        // Save assistant response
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

    // Default MIME types
    private String getDefaultContentType(String extension) {

        return switch (extension) {
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "pdf" -> "application/pdf";
            case "xlsx" ->
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "xls" -> "application/vnd.ms-excel";
            default -> "application/octet-stream";
        };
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

    // Get conversation messages
    @Transactional(readOnly = true)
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

    // Retrieve attachment securely
    @Transactional(readOnly = true)
    public AttachmentFile getAttachment(
            Long messageId,
            Integer index,
            Long userId) {

        if (index == null || index < 0) {
            throw new IllegalArgumentException(
                    "Invalid attachment index."
            );
        }

        ChatMessage message = chatMessageRepository
                .findById(messageId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Message not found.")
                );

        // Verify conversation ownership
        conversationService.getConversation(
                message.getConversation().getId(),
                userId
        );

        List<AttachmentData> attachments = message.getAttachments();

        if (attachments == null || index >= attachments.size()) {
            throw new IllegalArgumentException(
                    "Attachment not found."
            );
        }

        AttachmentData attachment = attachments.get(index);

        return new AttachmentFile(
                attachment.getFileName(),
                attachment.getContentType(),
                attachment.getFileData()
        );
    }
}
