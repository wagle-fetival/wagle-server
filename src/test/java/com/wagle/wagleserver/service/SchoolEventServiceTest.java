package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.SchoolEventRequest;
import com.wagle.wagleserver.dto.SchoolEventResponse;
import com.wagle.wagleserver.entity.SchoolEvent;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.SchoolEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SchoolEventServiceTest {

    private static final LocalDate START = LocalDate.of(2026, 12, 30);

    private SchoolEventRepository schoolEventRepository;
    private SchoolEventService schoolEventService;

    @BeforeEach
    void setUp() {
        schoolEventRepository = mock(SchoolEventRepository.class);
        schoolEventService = new SchoolEventService(schoolEventRepository);
        when(schoolEventRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void 등록시_앞뒤_공백을_지우고_빈_선택값은_null로_저장() {
        SchoolEventResponse response = schoolEventService.createSchoolEvent(
                new SchoolEventRequest(" 잔반 제로 데이 ", " 급식실 ", START, START.plusDays(2), " ", ""));

        assertThat(response.title()).isEqualTo("잔반 제로 데이");
        assertThat(response.host()).isEqualTo("급식실");
        assertThat(response.endDate()).isEqualTo(START.plusDays(2));
        assertThat(response.location()).isNull();
        assertThat(response.description()).isNull();
    }

    @Test
    void 종료일을_생략하면_시작일과_같은_하루짜리_행사() {
        SchoolEventResponse response = schoolEventService.createSchoolEvent(request("행사", "급식실", START, null));

        assertThat(response.endDate()).isEqualTo(START);
    }

    @Test
    void 잘못된_입력은_저장하지_않고_거부() {
        assertCreateError(request(" ", "급식실", START, null), ErrorCode.SCHOOL_EVENT_TITLE_INVALID);
        assertCreateError(request("a".repeat(101), "급식실", START, null), ErrorCode.SCHOOL_EVENT_TITLE_INVALID);
        assertCreateError(request("행사", null, START, null), ErrorCode.SCHOOL_EVENT_HOST_INVALID);
        assertCreateError(request("행사", "a".repeat(51), START, null), ErrorCode.SCHOOL_EVENT_HOST_INVALID);
        assertCreateError(request("행사", "급식실", null, null), ErrorCode.SCHOOL_EVENT_DATE_INVALID);
        assertCreateError(request("행사", "급식실", null, START), ErrorCode.SCHOOL_EVENT_DATE_INVALID);
        assertCreateError(request("행사", "급식실", START, START.minusDays(1)), ErrorCode.SCHOOL_EVENT_DATE_INVALID);
        assertCreateError(new SchoolEventRequest("행사", "급식실", START, null, "a".repeat(101), null),
                ErrorCode.SCHOOL_EVENT_LOCATION_TOO_LONG);
        assertCreateError(new SchoolEventRequest("행사", "급식실", START, null, null, "a".repeat(2001)),
                ErrorCode.SCHOOL_EVENT_DESCRIPTION_TOO_LONG);
        verify(schoolEventRepository, never()).save(any());
    }

    @Test
    void 주최_조건은_공백을_지우고_비어_있으면_전체_조회() {
        schoolEventService.getSchoolEvents(" 급식실 ");
        verify(schoolEventRepository).search("급식실");

        schoolEventService.getSchoolEvents(" ");
        verify(schoolEventRepository).search(null);
    }

    @Test
    void 삭제() {
        SchoolEvent event = new SchoolEvent();
        when(schoolEventRepository.findById(3L)).thenReturn(Optional.of(event));

        schoolEventService.deleteSchoolEvent(3L);

        verify(schoolEventRepository).delete(event);
    }

    @Test
    void 없는_id는_SCHOOL_EVENT_NOT_FOUND() {
        assertError(() -> schoolEventService.getSchoolEvent(999L), ErrorCode.SCHOOL_EVENT_NOT_FOUND);
        assertError(() -> schoolEventService.deleteSchoolEvent(999L), ErrorCode.SCHOOL_EVENT_NOT_FOUND);
    }

    private void assertCreateError(SchoolEventRequest request, ErrorCode expected) {
        assertError(() -> schoolEventService.createSchoolEvent(request), expected);
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }

    private SchoolEventRequest request(String title, String host, LocalDate startDate, LocalDate endDate) {
        return new SchoolEventRequest(title, host, startDate, endDate, null, null);
    }
}
