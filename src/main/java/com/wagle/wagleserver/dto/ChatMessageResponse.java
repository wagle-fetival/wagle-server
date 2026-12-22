package com.wagle.wagleserver.dto;

import com.wagle.wagleserver.entity.ChatMessage;

import java.time.LocalDateTime;

/** 익명 응원 톡 메시지 응답. 익명이므로 userId 등 작성자 정보는 내려주지 않는다. */
public record ChatMessageResponse(
        Long messageId,
        Long festivalId,
        String content,
        LocalDateTime createdAt
) {
    public static ChatMessageResponse from(ChatMessage message) {
        return new ChatMessageResponse(
                message.getId(),
                message.getFestivalId(),
                message.getContent(),
                message.getCreatedAt()
        );
    }
}
