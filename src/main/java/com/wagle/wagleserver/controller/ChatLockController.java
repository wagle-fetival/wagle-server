package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.ChatLockRequest;
import com.wagle.wagleserver.dto.ChatLockStatus;
import com.wagle.wagleserver.service.AdminGuard;
import com.wagle.wagleserver.service.ChatLockService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ChatLockController {

    private final ChatLockService chatLockService;
    private final AdminGuard adminGuard;

    public ChatLockController(ChatLockService chatLockService, AdminGuard adminGuard) {
        this.chatLockService = chatLockService;
        this.adminGuard = adminGuard;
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
        adminGuard.requireAdmin(session);
        Integer minutes = request == null ? null : request.minutes();
        String reason = request == null ? null : request.reason();
        return ResponseEntity.ok(chatLockService.lock(festivalId, minutes, reason));
    }

    /** 채팅방 잠금 해제 (관리자) */
    @DeleteMapping("/admin/festival/{festivalId}/chat-lock")
    public ResponseEntity<ChatLockStatus> unlockChat(@PathVariable Long festivalId, HttpSession session) {
        adminGuard.requireAdmin(session);
        return ResponseEntity.ok(chatLockService.unlock(festivalId));
    }
}
