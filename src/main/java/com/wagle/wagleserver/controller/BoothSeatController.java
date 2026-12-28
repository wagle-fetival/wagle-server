package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.BoothSeatRequest;
import com.wagle.wagleserver.dto.BoothSeatResponse;
import com.wagle.wagleserver.exception.UnauthorizedException;
import com.wagle.wagleserver.service.BoothSeatService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 부스 자리 (배치도 A1~D6) */
@RestController
public class BoothSeatController {

    private final BoothSeatService boothSeatService;

    public BoothSeatController(BoothSeatService boothSeatService) {
        this.boothSeatService = boothSeatService;
    }

    /** 축제의 전체 자리와 신청 상태 (로그인 불필요) */
    @GetMapping("/api/festival/{festivalId}/booth-seats")
    public ResponseEntity<List<BoothSeatResponse>> getSeats(@PathVariable Long festivalId) {
        return ResponseEntity.ok(boothSeatService.getSeats(festivalId));
    }

    /** 자리 등록/변경 (부스 등록자, 관리자). 이미 신청된 자리면 409 */
    @PostMapping("/api/booths/{boothId}/seat")
    public ResponseEntity<BoothSeatResponse> assignSeat(@PathVariable Long boothId,
                                                        @RequestBody BoothSeatRequest request,
                                                        HttpSession session) {
        return ResponseEntity.ok(boothSeatService.assign(boothId, request.seat(), requireLogin(session)));
    }

    /** 자리 취소 (부스 등록자, 관리자) */
    @DeleteMapping("/api/booths/{boothId}/seat")
    public ResponseEntity<String> releaseSeat(@PathVariable Long boothId, HttpSession session) {
        boothSeatService.release(boothId, requireLogin(session));
        return ResponseEntity.ok("부스 자리가 취소되었습니다.");
    }

    private Long requireLogin(HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        return loginUserId;
    }
}
