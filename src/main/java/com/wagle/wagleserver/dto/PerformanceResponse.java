package com.wagle.wagleserver.dto;

import com.wagle.wagleserver.entity.Performance;

import java.time.LocalDateTime;

/** 공연 응답. 프론트가 따로 조인하지 않도록 위치 이름을 함께 내려준다. (password 제외) */
public record PerformanceResponse(
        Long id,
        Long festivalId,
        Long userId,
        Long locationId,
        String locationName,
        String performer,
        String genre,
        String description,
        LocalDateTime startTime,
        LocalDateTime endTime,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static PerformanceResponse of(Performance performance, String locationName) {
        return new PerformanceResponse(
                performance.getId(),
                performance.getFestivalId(),
                performance.getUserId(),
                performance.getLocationId(),
                locationName,
                performance.getPerformer(),
                performance.getGenre(),
                performance.getDescription(),
                performance.getStartTime(),
                performance.getEndTime(),
                performance.getCreatedAt(),
                performance.getUpdatedAt()
        );
    }
}
