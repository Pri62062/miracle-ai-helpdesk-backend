
package com.miracle.aihelpdesk.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.miracle.aihelpdesk.entity.ChatMessage;

public record ChatMessageResponse(

        Long id,

        String role,

        String content,

        LocalDateTime createdAt,

        List<AttachmentResponse> attachments

) {

    public static ChatMessageResponse from(ChatMessage message) {

        List<AttachmentResponse> attachments =
                message.getAttachments() == null
                ? List.of()
                : java.util.stream.IntStream
                        .range(0, message.getAttachments().size())
                        .mapToObj(index -> {

                            var attachment = message.getAttachments().get(index);

                            return new AttachmentResponse(
                                    index,
                                    attachment.getFileName(),
                                    attachment.getContentType(),
                                    attachment.getFileSize(),
                                    "/chat/attachments/" + message.getId() + "/" + index
                            );
                        })
                        .toList();

        return new ChatMessageResponse(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.getCreatedAt(),
                attachments
        );
    }

    public record AttachmentResponse(

            Integer index,

            String fileName,

            String contentType,

            Long fileSize,

            String url

    ) {
    }
}
