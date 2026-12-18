
package com.miracle.aihelpdesk.ai;

import java.util.List;
import java.util.Map;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.content.Media;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AssistantService {

    private final ChatClient chatClient;
    private final PromptService promptService;
    private final TicketTools ticketTools;

    public String chat(
            String conversationId,
            String userMessage,
            Long userId,
            String modelName,
            String documentContext,
            List<Media> media) {

        System.out.println("Selected AI Model: " + modelName);

        String text = userMessage == null
                ? ""
                : userMessage.trim();

        StringBuilder completeMessage = new StringBuilder();

        // Add user's question
        if (!text.isEmpty()) {
            completeMessage.append(text);
        }

        boolean hasDocumentContext =
                documentContext != null && !documentContext.isBlank();

        // Add extracted PDF and Excel content
        if (hasDocumentContext) {
            completeMessage.append("\n\n")
                    .append("Uploaded Document Contents:")
                    .append("\n")
                    .append(documentContext)
                    .append("\n\n")
                    .append("Use the uploaded document contents to answer "
                            + "the user's question. "
                            + "Do not invent information that is not "
                            + "present in the documents.");
        }

        boolean hasImages = media != null && !media.isEmpty();

        // Handle document-only uploads
        if (text.isEmpty() && hasDocumentContext) {
            completeMessage.insert(
                    0,
                    "Please analyze the uploaded documents and summarize "
                    + "their important information.\n\n"
            );
        }

        // Handle image-only uploads
        if (text.isEmpty() && !hasDocumentContext && hasImages) {
            completeMessage.append(
                    "Please analyze the attached images and describe "
                    + "their important information."
            );
        }

        String finalMessage = completeMessage.toString();

        // Validate message and attachments
        if (finalMessage.isBlank() && !hasImages) {
            throw new IllegalArgumentException(
                    "Please provide a message or an attachment."
            );
        }

        UserMessage message;

        // Text-only or document-based message
        if (!hasImages) {
            message = new UserMessage(finalMessage);
        } else {
            // Text + multiple images
            message = UserMessage.builder()
                    .text(finalMessage)
                    .media(media)
                    .build();
        }

        // Send request to Gemini
        return chatClient.prompt()
                .system(promptService.getSystemPrompt())
                .messages(message)
                .tools(ticketTools)
                .toolContext(Map.of("userId", userId))
                .advisors(SessionAdvisors.session(conversationId))
                .call()
                .content();
    }
}
