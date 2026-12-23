package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.BoothReviewCreateRequest;
import com.wagle.wagleserver.dto.BoothReviewResponse;
import com.wagle.wagleserver.entity.BoothReview;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.repository.BoothReviewRepository;
import com.wagle.wagleserver.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BoothReviewServiceTest {

    private BoothReviewRepository boothReviewRepository;
    private UserRepository userRepository;
    private BoothReviewService boothReviewService;

    @BeforeEach
    void setUp() {
        boothReviewRepository = mock(BoothReviewRepository.class);
        userRepository = mock(UserRepository.class);
        boothReviewService = new BoothReviewService(boothReviewRepository, mock(ModerationService.class), userRepository);
        when(boothReviewRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void 등록_응답에_작성자_이름_포함() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(user(7L, "김와글")));
        BoothReviewCreateRequest request = new BoothReviewCreateRequest();
        request.setContent("맛있어요");

        BoothReviewResponse response = boothReviewService.createReview(3L, request, 7L);

        assertThat(response.name()).isEqualTo("김와글");
        assertThat(response.userId()).isEqualTo(7L);
        assertThat(response.boothId()).isEqualTo(3L);
        assertThat(response.content()).isEqualTo("맛있어요");
    }

    @Test
    void 목록은_이름을_한_번에_조회하고_탈퇴한_사용자는_null() {
        when(boothReviewRepository.findByBoothId(3L))
                .thenReturn(List.of(review(7L), review(8L), review(7L), review(99L), review(null)));
        when(userRepository.findAllById(List.of(7L, 8L, 99L)))
                .thenReturn(List.of(user(7L, "김와글"), user(8L, "이와글")));

        assertThat(boothReviewService.getReviewsByBooth(3L)).extracting(BoothReviewResponse::name)
                .containsExactly("김와글", "이와글", "김와글", null, null);
        verify(userRepository, times(1)).findAllById(any());
        verify(userRepository, never()).findById(any());
    }

    private BoothReview review(Long userId) {
        BoothReview review = new BoothReview();
        review.setBoothId(3L);
        review.setUserId(userId);
        return review;
    }

    private User user(Long id, String name) {
        User user = new User();
        user.setUserId(id);
        user.setName(name);
        return user;
    }
}
