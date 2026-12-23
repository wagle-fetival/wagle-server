package com.wagle.wagleserver.dto;

/** 명예의 전당 등록/수정 요청 (관리자). 수정 시 null인 값은 바꾸지 않고, imageUrl은 빈 문자열이면 지운다 */
public record HallOfFameRequest(
        Long festivalId,
        Integer year,
        Integer rank,
        String awardName,
        String teamName,
        String title,
        String description,
        String imageUrl
) {
}
