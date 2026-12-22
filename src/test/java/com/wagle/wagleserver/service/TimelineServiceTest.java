package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.TimelineItemResponse;
import com.wagle.wagleserver.dto.TimelineStatus;
import com.wagle.wagleserver.entity.Location;
import com.wagle.wagleserver.entity.Performance;
import com.wagle.wagleserver.repository.FestivalRepository;
import com.wagle.wagleserver.repository.LocationRepository;
import com.wagle.wagleserver.repository.PerformanceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TimelineServiceTest {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 10, 1, 14, 0, 0);

    private PerformanceRepository performanceRepository;
    private FestivalRepository festivalRepository;
    private LocationRepository locationRepository;
    private TimelineService timelineService;

    @BeforeEach
    void setUp() {
        performanceRepository = mock(PerformanceRepository.class);
        festivalRepository = mock(FestivalRepository.class);
        locationRepository = mock(LocationRepository.class);
        Clock fixed = Clock.fixed(NOW.atZone(KST).toInstant(), KST);
        timelineService = new TimelineService(performanceRepository, festivalRepository, locationRepository, fixed);
        when(festivalRepository.existsById(1L)).thenReturn(true);
    }

    @Test
    void 시간순_정렬_상태_남은분_문구_계산() {
        Location location = new Location();
        location.setId(1L);
        location.setName("운동장");
        when(locationRepository.findAll()).thenReturn(List.of(location));
        when(performanceRepository.findByFestivalId(1L)).thenReturn(List.of(
                performance(1L, NOW.plusMinutes(30), NOW.plusMinutes(60), 1L),   // 예정
                performance(2L, null, null, null),                               // 시간 미정
                performance(3L, NOW.minusMinutes(90), NOW.minusMinutes(30), 1L), // 종료
                performance(4L, NOW.minusMinutes(10), NOW.plusMinutes(20), 99L)  // 진행중, 없는 위치
        ));

        List<TimelineItemResponse> result = timelineService.getTimeline(1L);

        assertThat(result).extracting(TimelineItemResponse::performanceId).containsExactly(3L, 4L, 1L, 2L);
        assertThat(result).extracting(TimelineItemResponse::status).containsExactly(
                TimelineStatus.ENDED, TimelineStatus.ONGOING, TimelineStatus.UPCOMING, TimelineStatus.UNSCHEDULED);
        assertThat(result).extracting(TimelineItemResponse::statusLabel).containsExactly("종료", "진행중", "예정", "시간 미정");
        assertThat(result).extracting(TimelineItemResponse::minutesUntilStart).containsExactly(null, null, 30L, null);
        assertThat(result.get(2).message()).isEqualTo("공연 시작까지 30분 남았습니다");
        assertThat(result.get(1).message()).isEqualTo("공연이 진행 중입니다");
        assertThat(result.get(0).message()).isEqualTo("공연이 종료되었습니다");
        assertThat(result).extracting(TimelineItemResponse::locationName).containsExactly("운동장", null, "운동장", null);
    }

    @Test
    void 상태_경계값() {
        // 시작 시각 정각이면 진행중, 종료 시각 정각이면 종료
        assertThat(TimelineService.statusOf(performance(1L, NOW, NOW.plusMinutes(10), null), NOW))
                .isEqualTo(TimelineStatus.ONGOING);
        assertThat(TimelineService.statusOf(performance(1L, NOW.minusMinutes(10), NOW, null), NOW))
                .isEqualTo(TimelineStatus.ENDED);
        // 종료 시간이 없으면 시작 후 계속 진행중
        assertThat(TimelineService.statusOf(performance(1L, NOW.minusHours(5), null, null), NOW))
                .isEqualTo(TimelineStatus.ONGOING);
    }

    @Test
    void 남은_분은_올림_최소_1분() {
        assertThat(TimelineService.minutesUntil(NOW, NOW.plusSeconds(1))).isEqualTo(1);
        assertThat(TimelineService.minutesUntil(NOW, NOW.plusSeconds(60))).isEqualTo(1);
        assertThat(TimelineService.minutesUntil(NOW, NOW.plusSeconds(61))).isEqualTo(2);
        assertThat(TimelineService.minutesUntil(NOW, NOW.plusMinutes(10))).isEqualTo(10);
    }

    @Test
    void 없는_축제면_예외() {
        when(festivalRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> timelineService.getTimeline(999L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("축제를 찾을 수 없습니다.");
    }

    private Performance performance(Long id, LocalDateTime start, LocalDateTime end, Long locationId) {
        Performance performance = new Performance();
        performance.setId(id);
        performance.setStartTime(start);
        performance.setEndTime(end);
        performance.setLocationId(locationId);
        performance.setPerformer("공연" + id);
        return performance;
    }
}
