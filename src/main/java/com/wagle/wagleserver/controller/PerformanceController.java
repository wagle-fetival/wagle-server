package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.PerformanceCreateRequest;
import com.wagle.wagleserver.dto.PerformanceUpdateRequest;
import com.wagle.wagleserver.dto.PerformanceDeleteRequest;
import com.wagle.wagleserver.dto.PerformanceResponse;
import com.wagle.wagleserver.entity.Performance;
import com.wagle.wagleserver.exception.UnauthorizedException;
import com.wagle.wagleserver.service.PerformanceService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/perfor")
public class PerformanceController {

    private final PerformanceService performanceService;

    public PerformanceController(PerformanceService performanceService) {
        this.performanceService = performanceService;
    }

    @PostMapping
    public ResponseEntity<PerformanceResponse> createPerformance(@RequestBody PerformanceCreateRequest request,
                                                         HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        Performance performance = performanceService.createPerformance(request, loginUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(performanceService.toResponse(performance));
    }

    // 예: /api/perfor?festivalId=1 (festivalId 생략 시 전체)
    @GetMapping
    public ResponseEntity<List<PerformanceResponse>> getAllPerformances(@RequestParam(required = false) Long festivalId) {
        return ResponseEntity.ok(performanceService.toResponses(performanceService.getPerformances(festivalId)));
    }

    @GetMapping("/{performanceId}")
    public ResponseEntity<PerformanceResponse> getPerformance(@PathVariable Long performanceId) {
        Performance performance = performanceService.getPerformance(performanceId)
                .orElseThrow(() -> new RuntimeException("공연을 찾을 수 없습니다."));
        return ResponseEntity.ok(performanceService.toResponse(performance));
    }

    @PatchMapping("/{performanceId}")
    public ResponseEntity<PerformanceResponse> updatePerformance(@PathVariable Long performanceId,
                                                           @RequestBody PerformanceUpdateRequest request,
                                                           HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        Performance performance = performanceService.updatePerformance(performanceId, request, loginUserId);
        return ResponseEntity.ok(performanceService.toResponse(performance));
    }

    @DeleteMapping("/{performanceId}")
    public ResponseEntity<String> deletePerformance(@PathVariable Long performanceId,
                                                    @RequestBody(required = false) PerformanceDeleteRequest request,
                                                    HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        performanceService.deletePerformance(performanceId, request, loginUserId);
        return ResponseEntity.ok("공연이 삭제되었습니다.");
    }

}
