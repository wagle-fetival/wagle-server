package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.FestivalCreateRequest;
import com.wagle.wagleserver.dto.FestivalUpdateRequest;
import com.wagle.wagleserver.dto.TimelineItemResponse;
import com.wagle.wagleserver.entity.Festival;
import com.wagle.wagleserver.service.AdminGuard;
import com.wagle.wagleserver.service.FestivalService;
import com.wagle.wagleserver.service.TimelineService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/festival")
public class FestivalController {

    private final FestivalService festivalService;
    private final TimelineService timelineService;
    private final AdminGuard adminGuard;

    public FestivalController(FestivalService festivalService, TimelineService timelineService, AdminGuard adminGuard) {
        this.festivalService = festivalService;
        this.timelineService = timelineService;
        this.adminGuard = adminGuard;
    }

    /** 축제 등록 (관리자) */
    @PostMapping
    public ResponseEntity<Festival> createFestival(@RequestBody FestivalCreateRequest request,
                                                     HttpSession session) {
        Long adminId = adminGuard.requireAdmin(session);
        Festival festival = festivalService.createFestival(request, adminId);
        return ResponseEntity.status(HttpStatus.CREATED).body(festival);
    }

    /** 축제 목록. name(부분 일치)과 year로 거를 수 있고, 둘 다 없으면 전체 (로그인 불필요) */
    @GetMapping
    public ResponseEntity<List<Festival>> getFestivals(@RequestParam(required = false) String name,
                                                        @RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(festivalService.getFestivals(name, year));
    }

    @GetMapping("/{festivalId}")
    public ResponseEntity<Festival> getFestival(@PathVariable Long festivalId) {
        Festival festival = festivalService.getFestival(festivalId)
                .orElseThrow(() -> new RuntimeException("축제를 찾을 수 없습니다."));
        return ResponseEntity.ok(festival);
    }

    /** 실시간 타임라인: 공연을 시간순으로, 상태(예정/진행중/종료)와 시작까지 남은 분을 함께 반환 (로그인 불필요) */
    @GetMapping("/{festivalId}/timeline")
    public ResponseEntity<List<TimelineItemResponse>> getTimeline(@PathVariable Long festivalId) {
        return ResponseEntity.ok(timelineService.getTimeline(festivalId));
    }

    /** 축제 수정 (관리자). 만든 사람이 아니어도 되고 비밀번호는 확인하지 않는다 */
    @PatchMapping("/{festivalId}")
    public ResponseEntity<Festival> updateFestival(@PathVariable Long festivalId,
                                                     @RequestBody FestivalUpdateRequest request,
                                                     HttpSession session) {
        adminGuard.requireAdmin(session);
        Festival festival = festivalService.updateFestival(festivalId, request);
        return ResponseEntity.ok(festival);
    }

    /** 축제 삭제 (관리자). 만든 사람이 아니어도 되고 비밀번호는 확인하지 않는다 */
    @DeleteMapping("/{festivalId}")
    public ResponseEntity<String> deleteFestival(@PathVariable Long festivalId,
                                                   HttpSession session) {
        adminGuard.requireAdmin(session);
        festivalService.deleteFestival(festivalId);
        return ResponseEntity.ok("축제가 삭제되었습니다.");
    }

}
