package com.wagle.wagleserver.dto;

import com.wagle.wagleserver.entity.HallOfFame;

import java.time.LocalDateTime;

/** 명예의 전당 응답. festivalName은 등록 시점의 축제 이름 (축제가 삭제돼도 유지) */
public record HallOfFameResponse(
        Long id,
        Long festivalId,
        String festivalName,
        Integer year,
        Integer rank,
        String awardName,
        String teamName,
        String title,
        String description,
        String imageUrl,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static HallOfFameResponse of(HallOfFame hallOfFame) {
        return new HallOfFameResponse(
                hallOfFame.getId(),
                hallOfFame.getFestivalId(),
                hallOfFame.getFestivalName(),
                hallOfFame.getYear(),
                hallOfFame.getRanking(),
                hallOfFame.getAwardName(),
                hallOfFame.getTeamName(),
                hallOfFame.getTitle(),
                hallOfFame.getDescription(),
                hallOfFame.getImageUrl(),
                hallOfFame.getCreatedAt(),
                hallOfFame.getUpdatedAt()
        );
    }
}
