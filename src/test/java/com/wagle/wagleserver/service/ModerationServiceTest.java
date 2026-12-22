package com.wagle.wagleserver.service;

import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ModerationServiceTest {

    private ProfanityFilter profanityFilter;
    private BadWordingService badWordingService;
    private ModerationService moderationService;

    @BeforeEach
    void setUp() {
        profanityFilter = mock(ProfanityFilter.class);
        badWordingService = mock(BadWordingService.class);
        moderationService = new ModerationService(profanityFilter, badWordingService);
    }

    @Test
    void 감지되면_기록하고_PROFANITY_DETECTED() {
        when(profanityFilter.detect("나쁜말")).thenReturn(Optional.of("나쁜"));

        assertThatThrownBy(() -> moderationService.assertClean("나쁜말", 5L, ModerationService.ACTION_BLOCKED_CHAT))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.PROFANITY_DETECTED);
        verify(badWordingService).record(5L, "나쁜", ModerationService.ACTION_BLOCKED_CHAT);
    }

    @Test
    void 기록_저장이_실패해도_차단은_유지() {
        when(profanityFilter.detect(anyString())).thenReturn(Optional.of("나쁜"));
        when(badWordingService.record(any(), any(), any())).thenThrow(new IllegalStateException("db down"));

        assertThatThrownBy(() -> moderationService.assertClean("나쁜말", 5L, ModerationService.ACTION_BLOCKED_REVIEW))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void 깨끗하면_통과하고_기록하지_않음() {
        when(profanityFilter.detect(anyString())).thenReturn(Optional.empty());

        assertThatCode(() -> moderationService.assertClean("좋아요", 5L, ModerationService.ACTION_BLOCKED_CHAT))
                .doesNotThrowAnyException();
        verify(badWordingService, never()).record(any(), any(), any());
    }
}
