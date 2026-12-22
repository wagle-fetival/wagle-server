package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.BoothReviewCreateRequest;
import com.wagle.wagleserver.entity.BoothReview;
import com.wagle.wagleserver.repository.BoothReviewRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BoothReviewService {

    private final BoothReviewRepository boothReviewRepository;
    private final ModerationService moderationService;

    public BoothReviewService(BoothReviewRepository boothReviewRepository, ModerationService moderationService) {
        this.boothReviewRepository = boothReviewRepository;
        this.moderationService = moderationService;
    }

    public BoothReview createReview(Long boothId, BoothReviewCreateRequest request, Long loginUserId) {
        // 욕설이 감지되면 저장하지 않고 400 PROFANITY_DETECTED
        moderationService.assertClean(request.getContent(), loginUserId, ModerationService.ACTION_BLOCKED_REVIEW);

        BoothReview review = new BoothReview();
        review.setBoothId(boothId);
        review.setUserId(loginUserId);
        review.setContent(request.getContent());

        return boothReviewRepository.save(review);
    }

    public List<BoothReview> getReviewsByBooth(Long boothId) {
        return boothReviewRepository.findByBoothId(boothId);
    }
}