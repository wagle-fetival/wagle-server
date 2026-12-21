package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.PerformanceCreateRequest;
import com.wagle.wagleserver.dto.PerformanceUpdateRequest;
import com.wagle.wagleserver.dto.PerformanceDeleteRequest;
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
    public ResponseEntity<Performance> createPerformance(@RequestBody PerformanceCreateRequest request,
                                                         HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        Performance performance = performanceService.createPerformance(request, loginUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(performance);
    }

    @GetMapping
    public ResponseEntity<List<Performance>> getAllPerformances() {
        return ResponseEntity.ok(performanceService.getAllPerformances());
    }

    @GetMapping("/{performanceId}")
    public ResponseEntity<Performance> getPerformance(@PathVariable Long performanceId) {
        Performance performance = performanceService.getPerformance(performanceId)
                .orElseThrow(() -> new RuntimeException("공연을 찾을 수 없습니다."));
        return ResponseEntity.ok(performance);
    }

    @PatchMapping("/{performanceId}")
    public ResponseEntity<Performance> updatePerformance(@PathVariable Long performanceId,
                                                           @RequestBody PerformanceUpdateRequest request,
                                                           HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        Performance performance = performanceService.updatePerformance(performanceId, request, loginUserId);
        return ResponseEntity.ok(performance);
    }

    @DeleteMapping("/{performanceId}")
    public ResponseEntity<String> deletePerformance(@PathVariable Long performanceId,
                                                    @RequestBody PerformanceDeleteRequest request,
                                                    HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        performanceService.deletePerformance(performanceId, request, loginUserId);
        return ResponseEntity.ok("공연이 삭제되었습니다.");
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntimeException(RuntimeException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<String> handleUnauthorized(UnauthorizedException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    }
}
