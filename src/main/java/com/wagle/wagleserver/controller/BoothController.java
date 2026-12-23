package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.BoothCreateRequest;
import com.wagle.wagleserver.dto.BoothUpdateRequest;
import com.wagle.wagleserver.dto.BoothDeleteRequest;
import com.wagle.wagleserver.dto.BoothResponse;
import com.wagle.wagleserver.entity.Booth;
import com.wagle.wagleserver.exception.UnauthorizedException;
import com.wagle.wagleserver.service.BoothService;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/booths")
public class BoothController {

    private final BoothService boothService;

    public BoothController(BoothService boothService) {
        this.boothService = boothService;
    }

    @PostMapping
    public ResponseEntity<BoothResponse> createBooth(@RequestBody BoothCreateRequest request,
                                             HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        Booth booth = boothService.createBooth(request, loginUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(boothService.toResponse(booth));
    }

    // 모든 조건은 선택. 예: /api/booths?festivalId=1&keyword=떡볶이&categoryId=2&grade=1 (삭제된 부스 제외)
    @GetMapping
    public ResponseEntity<List<BoothResponse>> getAllBooths(@RequestParam(required = false) Long festivalId,
                                                            @RequestParam(required = false) String keyword,
                                                            @RequestParam(required = false) Long categoryId,
                                                            @RequestParam(required = false) Integer grade) {
        List<Booth> booths = boothService.searchBooths(festivalId, keyword, categoryId, grade);
        return ResponseEntity.ok(boothService.toResponses(booths));
    }

    @GetMapping("/{boothId}")
    public ResponseEntity<BoothResponse> getBooth(@PathVariable Long boothId) {
        Booth booth = boothService.getBooth(boothId)
                .orElseThrow(() -> new RuntimeException("부스를 찾을 수 없습니다."));
        return ResponseEntity.ok(boothService.toResponse(booth));
    }

    @PatchMapping("/{boothId}")
public ResponseEntity<BoothResponse> updateBooth(@PathVariable Long boothId,
                                        @RequestBody BoothUpdateRequest request,
                                        HttpSession session) {
    Long loginUserId = (Long) session.getAttribute("userId");
    if (loginUserId == null) {
        throw new UnauthorizedException();
    }
    Booth booth = boothService.updateBooth(boothId, request, loginUserId);
    return ResponseEntity.ok(boothService.toResponse(booth));
}

@DeleteMapping("/{boothId}")
public ResponseEntity<String> deleteBooth(@PathVariable Long boothId,
                                        @RequestBody(required = false) BoothDeleteRequest request,
                                        HttpSession session) {
    Long loginUserId = (Long) session.getAttribute("userId");
    if (loginUserId == null) {
        throw new UnauthorizedException();
    }
    boothService.deleteBooth(boothId, request, loginUserId);
    return ResponseEntity.ok("부스가 삭제되었습니다.");
}

}
