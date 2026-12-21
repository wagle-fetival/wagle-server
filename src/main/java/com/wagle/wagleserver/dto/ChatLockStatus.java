package com.wagle.wagleserver.dto;

import java.time.LocalDateTime;

/** locked=false 이면 lockedUntil/reason 은 null. lockedUntil 이 null 이고 locked=true 면 수동 해제 전까지 잠금 */
public record ChatLockStatus(boolean locked, LocalDateTime lockedUntil, String reason) {
}
