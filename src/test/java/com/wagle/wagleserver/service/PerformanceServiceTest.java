package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.PerformanceCreateRequest;
import com.wagle.wagleserver.dto.PerformanceDeleteRequest;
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

import java.time.LocalDateTime;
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

    private static final Long ADMIN = 100L;
    private static final LocalDateTime TEN = LocalDateTime.of(2026, 12, 23, 10, 0);

    private PerformanceRepository performanceRepository;
    private LocationRepository locationRepository;
    private PerformanceService performanceService;

    @BeforeEach
    void setUp() {
        performanceRepository = mock(PerformanceRepository.class);
        locationRepository = mock(LocationRepository.class);
        AdminGuard adminGuard = mock(AdminGuard.class);
        when(adminGuard.isAdmin(ADMIN)).thenReturn(true);
        when(locationRepository.existsById(3L)).thenReturn(true);
        performanceService = new PerformanceService(performanceRepository, locationRepository, adminGuard);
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

    @Test
    void 학생이_등록할_때_보낸_시간과_장소는_무시() {
        Performance saved = performanceService.createPerformance(createRequest(TEN, TEN.minusHours(1), 99L), 7L);

        assertThat(saved.getStartTime()).isNull();
        assertThat(saved.getEndTime()).isNull();
        assertThat(saved.getLocationId()).isNull();
    }

    @Test
    void 학생이_수정할_때_보낸_시간과_장소는_무시하고_나머지만_수정() {
        Performance performance = ownedPerformance(TEN, TEN.plusHours(1));
        PerformanceUpdateRequest request = updateRequest(TEN.plusHours(5), TEN.plusHours(6), 99L);
        request.setPassword("1234");
        request.setPerformer("새 팀");

        performanceService.updatePerformance(1L, request, 7L);

        assertThat(performance.getPerformer()).isEqualTo("새 팀");
        assertThat(performance.getStartTime()).isEqualTo(TEN);
        assertThat(performance.getEndTime()).isEqualTo(TEN.plusHours(1));
        assertThat(performance.getLocationId()).isEqualTo(2L);
    }

    @Test
    void 관리자는_등록할_때_시간과_장소를_지정() {
        Performance saved = performanceService.createPerformance(createRequest(TEN, TEN.plusHours(1), 3L), ADMIN);

        assertThat(saved.getStartTime()).isEqualTo(TEN);
        assertThat(saved.getEndTime()).isEqualTo(TEN.plusHours(1));
        assertThat(saved.getLocationId()).isEqualTo(3L);
    }

    @Test
    void 관리자는_남의_공연을_비밀번호_없이_수정_삭제하고_시간과_장소를_지정() {
        Performance performance = ownedPerformance(null, null);

        performanceService.updatePerformance(1L, updateRequest(TEN, TEN, 3L), ADMIN); // 시작과 종료가 같으면 허용

        assertThat(performance.getStartTime()).isEqualTo(TEN);
        assertThat(performance.getEndTime()).isEqualTo(TEN);
        assertThat(performance.getLocationId()).isEqualTo(3L);
        assertThat(performance.getUserId()).isEqualTo(7L);

        performanceService.deletePerformance(1L, null, ADMIN);
        verify(performanceRepository).delete(performance);
    }

    @Test
    void 종료가_시작보다_빠르면_INVALID_PERFORMANCE_TIME() {
        assertError(() -> performanceService.createPerformance(createRequest(TEN, TEN.minusMinutes(1), null), ADMIN),
                ErrorCode.INVALID_PERFORMANCE_TIME);
        verify(performanceRepository, never()).save(any());
    }

    @Test
    void 시간을_하나만_수정하면_저장된_값과_비교() {
        Performance performance = ownedPerformance(TEN, TEN.plusHours(1));

        assertError(() -> performanceService.updatePerformance(1L, updateRequest(TEN.plusHours(2), null, null), ADMIN),
                ErrorCode.INVALID_PERFORMANCE_TIME);
        assertError(() -> performanceService.updatePerformance(1L, updateRequest(null, TEN.minusHours(1), null), ADMIN),
                ErrorCode.INVALID_PERFORMANCE_TIME);
        assertThat(performance.getStartTime()).isEqualTo(TEN);
        assertThat(performance.getEndTime()).isEqualTo(TEN.plusHours(1));

        performanceService.updatePerformance(1L, updateRequest(null, TEN.plusHours(3), null), ADMIN);
        assertThat(performance.getEndTime()).isEqualTo(TEN.plusHours(3));
        assertThat(performance.getLocationId()).isEqualTo(2L);
    }

    @Test
    void 시간이_없던_공연에_시작만_지정할_수_있다() {
        Performance performance = ownedPerformance(null, null);

        performanceService.updatePerformance(1L, updateRequest(TEN, null, null), ADMIN);

        assertThat(performance.getStartTime()).isEqualTo(TEN);
        assertThat(performance.getEndTime()).isNull();
    }

    @Test
    void 없는_장소면_LOCATION_NOT_FOUND() {
        ownedPerformance(null, null);

        assertError(() -> performanceService.updatePerformance(1L, updateRequest(null, null, 99L), ADMIN),
                ErrorCode.LOCATION_NOT_FOUND);
        assertError(() -> performanceService.createPerformance(createRequest(null, null, 99L), ADMIN),
                ErrorCode.LOCATION_NOT_FOUND);
        verify(performanceRepository, never()).save(any());
    }

    @Test
    void 학생은_비밀번호를_알아도_남의_공연을_수정_삭제할_수_없다() {
        ownedPerformance(null, null);
        PerformanceUpdateRequest update = new PerformanceUpdateRequest();
        update.setPassword("1234");
        PerformanceDeleteRequest delete = new PerformanceDeleteRequest();
        delete.setPassword("1234");

        assertThatThrownBy(() -> performanceService.updatePerformance(1L, update, 8L))
                .hasMessage("본인이 등록한 공연만 수정할 수 있습니다.");
        assertThatThrownBy(() -> performanceService.deletePerformance(1L, delete, 8L))
                .hasMessage("본인이 등록한 공연만 삭제할 수 있습니다.");
        assertThatThrownBy(() -> performanceService.deletePerformance(1L, null, 7L))
                .hasMessage("비밀번호가 일치하지 않습니다.");
        verify(performanceRepository, never()).save(any());
        verify(performanceRepository, never()).delete(any());
    }

    @Test
    void 비밀번호_없이_등록하면_본인은_비밀번호_없이_수정_삭제_남은_불가() {
        Performance performance = performanceService.createPerformance(createRequest(null, null, null), 7L);
        assertThat(performance.getPassword()).isEmpty();
        when(performanceRepository.findById(1L)).thenReturn(Optional.of(performance));

        PerformanceUpdateRequest update = new PerformanceUpdateRequest();
        update.setPerformer("새 팀");
        assertThatThrownBy(() -> performanceService.updatePerformance(1L, update, 8L))
                .hasMessage("본인이 등록한 공연만 수정할 수 있습니다.");
        assertThatThrownBy(() -> performanceService.deletePerformance(1L, null, 8L))
                .hasMessage("본인이 등록한 공연만 삭제할 수 있습니다.");

        assertThat(performanceService.updatePerformance(1L, update, 7L).getPerformer()).isEqualTo("새 팀");
        performanceService.deletePerformance(1L, null, 7L);
        verify(performanceRepository).delete(performance);
    }

    @Test
    void 등록시_비밀번호가_4자를_넘으면_EDIT_PASSWORD_TOO_LONG() {
        PerformanceCreateRequest request = createRequest(null, null, null);
        request.setPassword("12345");

        assertError(() -> performanceService.createPerformance(request, 7L), ErrorCode.EDIT_PASSWORD_TOO_LONG);
        verify(performanceRepository, never()).save(any());
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }

    private Performance ownedPerformance(LocalDateTime startTime, LocalDateTime endTime) {
        Performance performance = performance(1L, 2L);
        performance.setUserId(7L);
        performance.setPassword("1234");
        performance.setStartTime(startTime);
        performance.setEndTime(endTime);
        when(performanceRepository.findById(1L)).thenReturn(Optional.of(performance));
        return performance;
    }

    private PerformanceCreateRequest createRequest(LocalDateTime startTime, LocalDateTime endTime, Long locationId) {
        PerformanceCreateRequest request = new PerformanceCreateRequest();
        request.setStartTime(startTime);
        request.setEndTime(endTime);
        request.setLocationId(locationId);
        return request;
    }

    private PerformanceUpdateRequest updateRequest(LocalDateTime startTime, LocalDateTime endTime, Long locationId) {
        PerformanceUpdateRequest request = new PerformanceUpdateRequest();
        request.setStartTime(startTime);
        request.setEndTime(endTime);
        request.setLocationId(locationId);
        return request;
    }

    private Performance performance(Long id, Long locationId) {
        Performance performance = new Performance();
        performance.setId(id);
        performance.setLocationId(locationId);
        return performance;
    }
}
