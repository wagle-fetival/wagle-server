package com.wagle.wagleserver.dto;

import com.wagle.wagleserver.entity.FestivalTeam;

import java.time.LocalDateTime;

/** 참가 팀 응답. members, imageUrl은 없으면 null */
public record FestivalTeamResponse(
        Long id,
        Long festivalId,
        String name,
        String description,
        String members,
        String imageUrl,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static FestivalTeamResponse of(FestivalTeam team) {
        return new FestivalTeamResponse(
                team.getId(),
                team.getFestivalId(),
                team.getName(),
                team.getDescription(),
                team.getMembers(),
                team.getImageUrl(),
                team.getCreatedAt(),
                team.getUpdatedAt()
        );
    }
}
