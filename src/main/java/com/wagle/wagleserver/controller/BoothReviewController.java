package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.BoothReviewCreateRequest;
import com.wagle.wagleserver.dto.BoothReviewResponse;
import com.wagle.wagleserver.exception.UnauthorizedException;
import com.wagle.wagleserver.service.BoothReviewService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/booths/{boothId}/reviews")
public class BoothReviewController {

    private final BoothReviewService boothReviewService;

    public BoothReviewController(BoothReviewService boothReviewService) {
        this.boothReviewService = boothReviewService;
    }

    @PostMapping
    public ResponseEntity<BoothReviewResponse> createReview(@PathVariable Long boothId,
                                                     @RequestBody BoothReviewCreateRequest request,
                                                     HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        BoothReviewResponse review = boothReviewService.createReview(boothId, request, loginUserId);
        return ResponseEntity.status(HttpStatus.CREATED).body(review);
    }

    @GetMapping
    public ResponseEntity<List<BoothReviewResponse>> getReviews(@PathVariable Long boothId) {
        return ResponseEntity.ok(boothReviewService.getReviewsByBooth(boothId));
    }

}
