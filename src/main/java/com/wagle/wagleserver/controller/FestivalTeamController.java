package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.FestivalTeamRequest;
import com.wagle.wagleserver.dto.FestivalTeamResponse;
import com.wagle.wagleserver.service.AdminGuard;
import com.wagle.wagleserver.service.FestivalTeamService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/festival/{festivalId}/teams")
public class FestivalTeamController {

    private final FestivalTeamService festivalTeamService;
    private final AdminGuard adminGuard;

    public FestivalTeamController(FestivalTeamService festivalTeamService, AdminGuard adminGuard) {
        this.festivalTeamService = festivalTeamService;
        this.adminGuard = adminGuard;
    }

    /** 참가 팀 조회 (로그인 불필요). 예: /api/festival/1/teams?keyword=와글 (keyword 생략 시 전체) */
    @GetMapping
    public ResponseEntity<List<FestivalTeamResponse>> getTeams(@PathVariable Long festivalId,
                                                               @RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(festivalTeamService.getTeams(festivalId, keyword));
    }

    /** 참가 팀 등록 (관리자) */
    @PostMapping
    public ResponseEntity<FestivalTeamResponse> createTeam(@PathVariable Long festivalId,
                                                           @RequestBody FestivalTeamRequest request,
                                                           HttpSession session) {
        adminGuard.requireAdmin(session);
        return ResponseEntity.status(HttpStatus.CREATED).body(festivalTeamService.createTeam(festivalId, request));
    }

    /** 참가 팀 수정 (관리자). 보낸 값만 바뀐다 */
    @PatchMapping("/{teamId}")
    public ResponseEntity<FestivalTeamResponse> updateTeam(@PathVariable Long festivalId,
                                                           @PathVariable Long teamId,
                                                           @RequestBody FestivalTeamRequest request,
                                                           HttpSession session) {
        adminGuard.requireAdmin(session);
        return ResponseEntity.ok(festivalTeamService.updateTeam(festivalId, teamId, request));
    }

    /** 참가 팀 삭제 (관리자) */
    @DeleteMapping("/{teamId}")
    public ResponseEntity<String> deleteTeam(@PathVariable Long festivalId,
                                             @PathVariable Long teamId,
                                             HttpSession session) {
        adminGuard.requireAdmin(session);
        festivalTeamService.deleteTeam(festivalId, teamId);
        return ResponseEntity.ok("참가 팀이 삭제되었습니다.");
    }
}
