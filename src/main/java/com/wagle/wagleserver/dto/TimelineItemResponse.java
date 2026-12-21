package com.wagle.wagleserver.dto;

import java.time.LocalDateTime;

/**
 * 타임라인 항목 1개 (공연).
 * minutesUntilStart: UPCOMING일 때만 값(올림, 최소 1), 그 외 상태는 null
 * message: 예) "공연 시작까지 15분 남았습니다", "공연이 진행 중입니다", "공연이 종료되었습니다"
 */
public record TimelineItemResponse(
        Long performanceId,
        String performer,
        String description,
        Long locationId,
        String locationName,
        LocalDateTime startTime,
        LocalDateTime endTime,
        TimelineStatus status,
        String statusLabel,
        Long minutesUntilStart,
        String message
) {
}
