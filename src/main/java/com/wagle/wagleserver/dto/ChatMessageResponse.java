package com.wagle.wagleserver.dto;

import com.wagle.wagleserver.entity.ChatMessage;

import java.time.LocalDateTime;

/**
 * 응원 톡 메시지 응답 (실명제). 보낸 사람은 nickname(users.name)으로만 표시하고 userId는 내려주지 않는다.
 * 탈퇴한 사용자의 메시지는 nickname이 null.
 */
public record ChatMessageResponse(
        Long messageId,
        Long festivalId,
        String nickname,
        String content,
        LocalDateTime createdAt
) {
    public static ChatMessageResponse of(ChatMessage message, String nickname) {
        return new ChatMessageResponse(
                message.getId(),
                message.getFestivalId(),
                nickname,
                message.getContent(),
                message.getCreatedAt()
        );
    }
}
