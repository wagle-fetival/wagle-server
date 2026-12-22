package com.wagle.wagleserver.dto;

import com.wagle.wagleserver.entity.ChatMessage;

import java.time.LocalDateTime;

/**
 * 응원 톡 메시지 응답 (실명제). 보낸 사람 userId와 이름(users.name, User 응답의 name과 동일)을 포함한다.
 * 프론트는 userId를 /api/users/me 의 userId와 비교해 내 메시지를 구분한다. 탈퇴한 사용자의 메시지는 name이 null.
 */
public record ChatMessageResponse(
        Long messageId,
        Long festivalId,
        Long userId,
        String name,
        String content,
        LocalDateTime createdAt
) {
    public static ChatMessageResponse of(ChatMessage message, String name) {
        return new ChatMessageResponse(
                message.getId(),
                message.getFestivalId(),
                message.getUserId(),
                name,
                message.getContent(),
                message.getCreatedAt()
        );
    }
}
