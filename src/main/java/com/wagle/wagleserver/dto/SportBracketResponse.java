package com.wagle.wagleserver.dto;

/** 대진표 응답. 프론트 SportBracket 타입과 같다 */
public record SportBracketResponse(Long id, String sport, BracketNode root) {
}
