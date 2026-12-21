package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.ChatLockRequest;
import com.wagle.wagleserver.dto.ChatLockStatus;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.exception.UnauthorizedException;
import com.wagle.wagleserver.service.ChatLockService;
import com.wagle.wagleserver.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ChatLockController {

    private final ChatLockService chatLockService;
    private final UserService userService;

    public ChatLockController(ChatLockService chatLockService, UserService userService) {
        this.chatLockService = chatLockService;
        this.userService = userService;
    }

    /** 채팅방 잠금 상태 조회 (누구나) */
    @GetMapping("/festival/{festivalId}/chat-lock")
    public ResponseEntity<ChatLockStatus> getChatLock(@PathVariable Long festivalId) {
        return ResponseEntity.ok(chatLockService.getStatus(festivalId));
    }

    /** 채팅방 잠금 (관리자). body 생략 또는 minutes 생략 시 해제할 때까지 잠금 */
    @PutMapping("/admin/festival/{festivalId}/chat-lock")
    public ResponseEntity<ChatLockStatus> lockChat(@PathVariable Long festivalId,
                                                   @RequestBody(required = false) ChatLockRequest request,
                                                   HttpSession session) {
        requireAdmin(session);
        Integer minutes = request == null ? null : request.minutes();
        String reason = request == null ? null : request.reason();
        return ResponseEntity.ok(chatLockService.lock(festivalId, minutes, reason));
    }

    /** 채팅방 잠금 해제 (관리자) */
    @DeleteMapping("/admin/festival/{festivalId}/chat-lock")
    public ResponseEntity<ChatLockStatus> unlockChat(@PathVariable Long festivalId, HttpSession session) {
        requireAdmin(session);
        return ResponseEntity.ok(chatLockService.unlock(festivalId));
    }

    // 로그인 안 했으면 401, 관리자가 아니면 403(ADMIN_ONLY)
    private void requireAdmin(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            throw new UnauthorizedException();
        }
        User user = userService.getUser(userId).orElseThrow(UnauthorizedException::new);
        if (!"ADMIN".equals(user.getRole())) {
            throw new BusinessException(ErrorCode.ADMIN_ONLY);
        }
    }
}
