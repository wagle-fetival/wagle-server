package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.ChatMessageCreateRequest;
import com.wagle.wagleserver.dto.ChatMessageResponse;
import com.wagle.wagleserver.exception.UnauthorizedException;
import com.wagle.wagleserver.service.ChatMessageService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 축제별 응원 톡 (실명제: 보낸 사람 userId·이름 표시). 실시간 갱신은 GET ?afterId= 폴링 방식 */
@RestController
@RequestMapping("/api/festival/{festivalId}/chat")
public class ChatController {

    private final ChatMessageService chatMessageService;

    public ChatController(ChatMessageService chatMessageService) {
        this.chatMessageService = chatMessageService;
    }

    /** 메시지 전송 (로그인 필수) */
    @PostMapping
    public ResponseEntity<ChatMessageResponse> send(@PathVariable Long festivalId,
                                                    @RequestBody ChatMessageCreateRequest request,
                                                    HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        ChatMessageResponse response = chatMessageService.send(festivalId, request.getContent(), loginUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /** 메시지 조회 (로그인 불필요). afterId 생략 시 최신 50개, 지정 시 그 이후 새 메시지 */
    @GetMapping
    public ResponseEntity<List<ChatMessageResponse>> getMessages(@PathVariable Long festivalId,
                                                                 @RequestParam(required = false) Long afterId) {
        return ResponseEntity.ok(chatMessageService.getMessages(festivalId, afterId));
    }
}
