package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.HallOfFameRequest;
import com.wagle.wagleserver.dto.HallOfFameResponse;
import com.wagle.wagleserver.service.AdminGuard;
import com.wagle.wagleserver.service.HallOfFameService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/hall-of-fame")
public class HallOfFameController {

    private final HallOfFameService hallOfFameService;
    private final AdminGuard adminGuard;

    public HallOfFameController(HallOfFameService hallOfFameService, AdminGuard adminGuard) {
        this.hallOfFameService = hallOfFameService;
        this.adminGuard = adminGuard;
    }

    /** 명예의 전당 조회 (로그인 불필요). 예: /api/hall-of-fame?year=2026&festivalId=1 (둘 다 생략 가능) */
    @GetMapping
    public ResponseEntity<List<HallOfFameResponse>> getHallOfFames(@RequestParam(required = false) Integer year,
                                                                   @RequestParam(required = false) Long festivalId) {
        return ResponseEntity.ok(hallOfFameService.getHallOfFames(year, festivalId));
    }

    /** 명예의 전당 등록 (관리자) */
    @PostMapping
    public ResponseEntity<HallOfFameResponse> createHallOfFame(@RequestBody HallOfFameRequest request,
                                                               HttpSession session) {
        adminGuard.requireAdmin(session);
        return ResponseEntity.status(HttpStatus.CREATED).body(hallOfFameService.createHallOfFame(request));
    }

    /** 명예의 전당 수정 (관리자). 보낸 값만 바뀐다 */
    @PatchMapping("/{id}")
    public ResponseEntity<HallOfFameResponse> updateHallOfFame(@PathVariable Long id,
                                                               @RequestBody HallOfFameRequest request,
                                                               HttpSession session) {
        adminGuard.requireAdmin(session);
        return ResponseEntity.ok(hallOfFameService.updateHallOfFame(id, request));
    }

    /** 명예의 전당 삭제 (관리자) */
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteHallOfFame(@PathVariable Long id, HttpSession session) {
        adminGuard.requireAdmin(session);
        hallOfFameService.deleteHallOfFame(id);
        return ResponseEntity.ok("명예의 전당 기록이 삭제되었습니다.");
    }
}
