package com.wagle.wagleserver.dto;

/** 참가 팀 등록/수정 요청 (관리자). 수정 시 null인 값은 바꾸지 않고, members·imageUrl은 빈 문자열이면 지운다 */
public record FestivalTeamRequest(String name, String description, String members, String imageUrl) {
}
