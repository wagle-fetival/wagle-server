package com.wagle.wagleserver.dto;

/** minutes: 잠금 시간(분). 생략하면 관리자가 해제할 때까지 잠금 */
public record ChatLockRequest(Integer minutes, String reason) {
}
