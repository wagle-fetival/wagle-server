package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.PerformanceCreateRequest;
import com.wagle.wagleserver.dto.PerformanceResponse;
import com.wagle.wagleserver.dto.PerformanceUpdateRequest;
import com.wagle.wagleserver.entity.Location;
import com.wagle.wagleserver.entity.Performance;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.LocationRepository;
import com.wagle.wagleserver.repository.PerformanceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PerformanceServiceTest {

    private PerformanceRepository performanceRepository;
    private LocationRepository locationRepository;
    private PerformanceService performanceService;

    @BeforeEach
    void setUp() {
        performanceRepository = mock(PerformanceRepository.class);
        locationRepository = mock(LocationRepository.class);
        performanceService = new PerformanceService(performanceRepository, locationRepository);
        when(performanceRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void 신청시_장르는_공백제거_후_저장() {
        PerformanceCreateRequest request = new PerformanceCreateRequest();
        request.setGenre("  밴드 ");

        Performance saved = performanceService.createPerformance(request, 1L);

        assertThat(saved.getGenre()).isEqualTo("밴드");
    }

    @Test
    void 신청시_장르가_비어있으면_null() {
        PerformanceCreateRequest request = new PerformanceCreateRequest();
        request.setGenre("   ");

        assertThat(performanceService.createPerformance(request, 1L).getGenre()).isNull();
    }

    @Test
    void 장르가_50자를_넘으면_INVALID_GENRE_LENGTH() {
        PerformanceCreateRequest request = new PerformanceCreateRequest();
        request.setGenre("a".repeat(51));

        assertThatThrownBy(() -> performanceService.createPerformance(request, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_GENRE_LENGTH);
        verify(performanceRepository, never()).save(any());
    }

    @Test
    void 장르는_50자까지_허용() {
        PerformanceCreateRequest request = new PerformanceCreateRequest();
        request.setGenre("a".repeat(50));

        assertThat(performanceService.createPerformance(request, 1L).getGenre()).hasSize(50);
    }

    @Test
    void 수정시_장르를_보내면_변경_안보내면_유지() {
        Performance performance = performance(1L, 1L);
        performance.setUserId(7L);
        performance.setPassword("1234");
        performance.setGenre("밴드");
        when(performanceRepository.findById(1L)).thenReturn(Optional.of(performance));

        PerformanceUpdateRequest keep = new PerformanceUpdateRequest();
        keep.setPassword("1234");
        assertThat(performanceService.updatePerformance(1L, keep, 7L).getGenre()).isEqualTo("밴드");

        PerformanceUpdateRequest change = new PerformanceUpdateRequest();
        change.setPassword("1234");
        change.setGenre("댄스");
        assertThat(performanceService.updatePerformance(1L, change, 7L).getGenre()).isEqualTo("댄스");
    }

    @Test
    void festivalId가_있으면_축제별_조회_없으면_전체() {
        performanceService.getPerformances(3L);
        verify(performanceRepository).findByFestivalId(3L);

        performanceService.getPerformances(null);
        verify(performanceRepository).findAll();
    }

    @Test
    void 목록_응답에_위치_이름_포함() {
        Location location = new Location();
        location.setId(1L);
        location.setName("운동장");
        when(locationRepository.findAll()).thenReturn(List.of(location));

        List<PerformanceResponse> result = performanceService.toResponses(
                List.of(performance(1L, 1L), performance(2L, null), performance(3L, 99L)));

        assertThat(result).extracting(PerformanceResponse::locationName).containsExactly("운동장", null, null);
    }

    private Performance performance(Long id, Long locationId) {
        Performance performance = new Performance();
        performance.setId(id);
        performance.setLocationId(locationId);
        return performance;
    }
}
