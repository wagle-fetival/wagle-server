package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.SportBracketRequest;
import com.wagle.wagleserver.dto.SportBracketResponse;
import com.wagle.wagleserver.service.AdminGuard;
import com.wagle.wagleserver.service.SportBracketService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/festival/{festivalId}/brackets")
public class SportBracketController {

    private final SportBracketService sportBracketService;
    private final AdminGuard adminGuard;

    public SportBracketController(SportBracketService sportBracketService, AdminGuard adminGuard) {
        this.sportBracketService = sportBracketService;
        this.adminGuard = adminGuard;
    }

    /** 축제의 대진표 전체 조회 (로그인 불필요) */
    @GetMapping
    public ResponseEntity<List<SportBracketResponse>> getBrackets(@PathVariable Long festivalId) {
        return ResponseEntity.ok(sportBracketService.getBrackets(festivalId));
    }

    /** 대진표 등록 (관리자) */
    @PostMapping
    public ResponseEntity<SportBracketResponse> createBracket(@PathVariable Long festivalId,
                                                              @RequestBody SportBracketRequest request,
                                                              HttpSession session) {
        adminGuard.requireAdmin(session);
        return ResponseEntity.status(HttpStatus.CREATED).body(sportBracketService.createBracket(festivalId, request));
    }

    /** 대진표 수정 (관리자). 전체를 다시 보낸다 */
    @PutMapping("/{bracketId}")
    public ResponseEntity<SportBracketResponse> updateBracket(@PathVariable Long festivalId,
                                                              @PathVariable Long bracketId,
                                                              @RequestBody SportBracketRequest request,
                                                              HttpSession session) {
        adminGuard.requireAdmin(session);
        return ResponseEntity.ok(sportBracketService.updateBracket(festivalId, bracketId, request));
    }

    /** 대진표 삭제 (관리자) */
    @DeleteMapping("/{bracketId}")
    public ResponseEntity<String> deleteBracket(@PathVariable Long festivalId,
                                                @PathVariable Long bracketId,
                                                HttpSession session) {
        adminGuard.requireAdmin(session);
        sportBracketService.deleteBracket(festivalId, bracketId);
        return ResponseEntity.ok("대진표가 삭제되었습니다.");
    }
}
