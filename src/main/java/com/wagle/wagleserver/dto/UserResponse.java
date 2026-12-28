package com.wagle.wagleserver.dto;

import com.wagle.wagleserver.entity.User;

import java.time.LocalDateTime;

/** 사용자 조회 응답. User를 그대로 내려줄 때와 필드가 같고, 본인이 아니면 email과 studentNumber는 null */
public record UserResponse(
        Long userId,
        String email,
        String name,
        Integer studentNumber,
        String profileImage,
        String role,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static UserResponse of(User user, boolean self) {
        return new UserResponse(
                user.getUserId(),
                self ? user.getEmail() : null,
                user.getName(),
                self ? user.getStudentNumber() : null,
                user.getProfileImage(),
                user.getRole(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
