package com.wagle.wagleserver.dto;

import com.wagle.wagleserver.entity.Booth;

import java.time.LocalDateTime;

/** 부스 응답. 프론트가 따로 조인하지 않도록 카테고리/위치 이름을 함께 내려준다. (password 제외) */
public record BoothResponse(
        Long boothId,
        Long festivalId,
        Long userId,
        Long categoryId,
        String categoryName,
        Long locationId,
        String locationName,
        Integer grade,
        String name,
        String description,
        String posterUrl,
        Boolean isDeleted,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static BoothResponse of(Booth booth, String categoryName, String locationName) {
        return new BoothResponse(
                booth.getBoothId(),
                booth.getFestivalId(),
                booth.getUserId(),
                booth.getCategoryId(),
                categoryName,
                booth.getLocationId(),
                locationName,
                booth.getGrade(),
                booth.getName(),
                booth.getDescription(),
                booth.getPosterUrl(),
                booth.getIsDeleted(),
                booth.getCreatedAt(),
                booth.getUpdatedAt()
        );
    }
}
