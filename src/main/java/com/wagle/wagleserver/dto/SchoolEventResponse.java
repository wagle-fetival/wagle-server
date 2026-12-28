package com.wagle.wagleserver.dto;

import com.wagle.wagleserver.entity.SchoolEvent;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 학교 자체 행사 응답 */
public record SchoolEventResponse(
        Long id,
        String title,
        String host,
        LocalDate startDate,
        LocalDate endDate,
        String location,
        String description,
        LocalDateTime createdAt
) {
    public static SchoolEventResponse of(SchoolEvent event) {
        return new SchoolEventResponse(
                event.getId(),
                event.getTitle(),
                event.getHost(),
                event.getStartDate(),
                event.getEndDate(),
                event.getLocation(),
                event.getDescription(),
                event.getCreatedAt()
        );
    }
}
