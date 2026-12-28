package com.wagle.wagleserver.dto;

import com.wagle.wagleserver.entity.BoothReview;

import java.time.LocalDateTime;

/** 부스 후기 응답. name은 작성자 이름(users.name)이고, 탈퇴한 사용자의 후기는 null */
public record BoothReviewResponse(
        Long id,
        Long boothId,
        Long userId,
        String name,
        String content,
        LocalDateTime createdAt
) {
    public static BoothReviewResponse of(BoothReview review, String name) {
        return new BoothReviewResponse(
                review.getId(),
                review.getBoothId(),
                review.getUserId(),
                name,
                review.getContent(),
                review.getCreatedAt()
        );
    }
}
