package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.BoothReviewCreateRequest;
import com.wagle.wagleserver.dto.BoothReviewResponse;
import com.wagle.wagleserver.entity.BoothReview;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.repository.BoothReviewRepository;
import com.wagle.wagleserver.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class BoothReviewService {

    private final BoothReviewRepository boothReviewRepository;
    private final ModerationService moderationService;
    private final UserRepository userRepository;

    public BoothReviewService(BoothReviewRepository boothReviewRepository,
                              ModerationService moderationService,
                              UserRepository userRepository) {
        this.boothReviewRepository = boothReviewRepository;
        this.moderationService = moderationService;
        this.userRepository = userRepository;
    }

    public BoothReviewResponse createReview(Long boothId, BoothReviewCreateRequest request, Long loginUserId) {
        // 욕설이 감지되면 저장하지 않고 400 PROFANITY_DETECTED
        moderationService.assertClean(request.getContent(), loginUserId, ModerationService.ACTION_BLOCKED_REVIEW);

        BoothReview review = new BoothReview();
        review.setBoothId(boothId);
        review.setUserId(loginUserId);
        review.setContent(request.getContent());

        BoothReview saved = boothReviewRepository.save(review);
        String name = userRepository.findById(loginUserId).map(User::getName).orElse(null);
        return BoothReviewResponse.of(saved, name);
    }

    /** 부스 후기 목록. 작성자 이름은 한 번에 조회해서 N+1 쿼리를 피한다 (탈퇴한 사용자는 null) */
    public List<BoothReviewResponse> getReviewsByBooth(Long boothId) {
        List<BoothReview> reviews = boothReviewRepository.findByBoothId(boothId);
        List<Long> userIds = reviews.stream().map(BoothReview::getUserId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> names = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getUserId, User::getName));
        return reviews.stream()
                .map(r -> BoothReviewResponse.of(r, r.getUserId() == null ? null : names.get(r.getUserId())))
                .toList();
    }
}