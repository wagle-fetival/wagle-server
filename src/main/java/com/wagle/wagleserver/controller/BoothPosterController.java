package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.BoothResponse;
import com.wagle.wagleserver.exception.UnauthorizedException;
import com.wagle.wagleserver.service.BoothPosterService;
import com.wagle.wagleserver.service.BoothService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** 부스 포스터. 조회는 부스 응답의 posterUrl 사용 */
@RestController
@RequestMapping("/api/booths/{boothId}/poster")
public class BoothPosterController {

    private final BoothPosterService boothPosterService;
    private final BoothService boothService;

    public BoothPosterController(BoothPosterService boothPosterService, BoothService boothService) {
        this.boothPosterService = boothPosterService;
        this.boothService = boothService;
    }

    /** 포스터 등록/교체 (form-data의 file). 바뀐 부스를 응답 */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<BoothResponse> uploadPoster(@PathVariable Long boothId,
                                                      @RequestParam("file") MultipartFile file,
                                                      HttpSession session) {
        Long loginUserId = requireLogin(session);
        return ResponseEntity.ok(boothService.toResponse(boothPosterService.update(boothId, file, loginUserId)));
    }

    /** 포스터 삭제 (posterUrl → null) */
    @DeleteMapping
    public ResponseEntity<BoothResponse> deletePoster(@PathVariable Long boothId, HttpSession session) {
        Long loginUserId = requireLogin(session);
        return ResponseEntity.ok(boothService.toResponse(boothPosterService.delete(boothId, loginUserId)));
    }

    private Long requireLogin(HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        return loginUserId;
    }
}
