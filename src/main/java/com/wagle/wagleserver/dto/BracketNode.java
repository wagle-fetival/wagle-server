package com.wagle.wagleserver.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * 대진표 한 칸. 프론트 타입: { team: string | null, children?: [왼쪽, 오른쪽] }
 * team은 경기 전이면 null 그대로 내려가고, children은 맨 아래 칸이면 필드 자체가 빠진다.
 */
public record BracketNode(
        @JsonInclude(JsonInclude.Include.ALWAYS) String team,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<BracketNode> children
) {
}
