package com.dobby.domain.repair.dto;

import com.dobby.domain.repair.entity.RepairMessage;

import java.time.LocalDateTime;

public record MessageResponse(
        Long messageId,
        Long senderId,
        String senderName,
        boolean mine,
        String content,
        LocalDateTime createdAt
) {
    public static MessageResponse of(RepairMessage m, Long viewerId) {
        return new MessageResponse(
                m.getId(),
                m.getSender().getId(),
                m.getSender().getDisplayName(),
                m.getSender().getId().equals(viewerId),
                m.getContent(),
                m.getCreatedAt()
        );
    }
}
