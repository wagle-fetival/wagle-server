package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.FestivalCreateRequest;
import com.wagle.wagleserver.dto.FestivalUpdateRequest;
import com.wagle.wagleserver.dto.FestivalDeleteRequest;
import com.wagle.wagleserver.dto.TimelineItemResponse;
import com.wagle.wagleserver.entity.Festival;
import com.wagle.wagleserver.exception.UnauthorizedException;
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

    public FestivalController(FestivalService festivalService, TimelineService timelineService) {
        this.festivalService = festivalService;
        this.timelineService = timelineService;
    }

    @PostMapping
    public ResponseEntity<Festival> createFestival(@RequestBody FestivalCreateRequest request,
                                                     HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        Festival festival = festivalService.createFestival(request, loginUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(festival);
    }

    @GetMapping
    public ResponseEntity<List<Festival>> getAllFestivals() {
        return ResponseEntity.ok(festivalService.getAllFestivals());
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

    @PatchMapping("/{festivalId}")
    public ResponseEntity<Festival> updateFestival(@PathVariable Long festivalId,
                                                     @RequestBody FestivalUpdateRequest request,
                                                     HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        Festival festival = festivalService.updateFestival(festivalId, request, loginUserId);
        return ResponseEntity.ok(festival);
    }

    @DeleteMapping("/{festivalId}")
    public ResponseEntity<String> deleteFestival(@PathVariable Long festivalId,
                                                   @RequestBody FestivalDeleteRequest request,
                                                   HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        festivalService.deleteFestival(festivalId, request, loginUserId);
        return ResponseEntity.ok("축제가 삭제되었습니다.");
    }

}
