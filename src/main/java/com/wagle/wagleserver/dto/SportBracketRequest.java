package com.wagle.wagleserver.dto;

/** 대진표 등록/수정 요청 (관리자). 수정은 PUT이라 전체를 다시 보낸다 */
public record SportBracketRequest(String sport, BracketNode root) {
}
