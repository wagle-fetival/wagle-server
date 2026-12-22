package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.TimelineItemResponse;
import com.wagle.wagleserver.dto.TimelineStatus;
import com.wagle.wagleserver.entity.Location;
import com.wagle.wagleserver.entity.Performance;
import com.wagle.wagleserver.repository.FestivalRepository;
import com.wagle.wagleserver.repository.LocationRepository;
import com.wagle.wagleserver.repository.PerformanceRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 축제 실시간 타임라인. AI 호출 없이 서버 현재 시각(KST) 기준으로 상태/남은 시간을 계산한다. */
@Service
public class TimelineService {

    private final PerformanceRepository performanceRepository;
    private final FestivalRepository festivalRepository;
    private final LocationRepository locationRepository;
    private final Clock clock;

    public TimelineService(PerformanceRepository performanceRepository,
                           FestivalRepository festivalRepository,
                           LocationRepository locationRepository,
                           Clock clock) {
        this.performanceRepository = performanceRepository;
        this.festivalRepository = festivalRepository;
        this.locationRepository = locationRepository;
        this.clock = clock;
    }

    /** 축제 공연을 시작 시간순(시간 미정은 맨 뒤)으로 정렬해 상태와 함께 반환 */
    public List<TimelineItemResponse> getTimeline(Long festivalId) {
        if (!festivalRepository.existsById(festivalId)) {
            throw new RuntimeException("축제를 찾을 수 없습니다.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        Map<Long, String> locationNames = locationRepository.findAll().stream()
                .collect(Collectors.toMap(Location::getId, Location::getName));

        return performanceRepository.findByFestivalId(festivalId).stream()
                .sorted(Comparator.comparing(Performance::getStartTime, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Performance::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(p -> toItem(p, now, p.getLocationId() == null ? null : locationNames.get(p.getLocationId())))
                .toList();
    }

    private TimelineItemResponse toItem(Performance p, LocalDateTime now, String locationName) {
        TimelineStatus status = statusOf(p, now);
        Long minutesUntilStart = status == TimelineStatus.UPCOMING ? minutesUntil(now, p.getStartTime()) : null;
        return new TimelineItemResponse(
                p.getId(),
                p.getPerformer(),
                p.getDescription(),
                p.getLocationId(),
                locationName,
                p.getStartTime(),
                p.getEndTime(),
                status,
                status.getLabel(),
                minutesUntilStart,
                messageOf(status, minutesUntilStart)
        );
    }

    // 시작 전: 예정 / 시작~종료 전: 진행중 (종료 시간이 없으면 시작 후 계속 진행중) / 종료 시간 이후: 종료
    static TimelineStatus statusOf(Performance p, LocalDateTime now) {
        if (p.getStartTime() == null) {
            return TimelineStatus.UNSCHEDULED;
        }
        if (now.isBefore(p.getStartTime())) {
            return TimelineStatus.UPCOMING;
        }
        if (p.getEndTime() == null || now.isBefore(p.getEndTime())) {
            return TimelineStatus.ONGOING;
        }
        return TimelineStatus.ENDED;
    }

    // 남은 시간을 분 단위로 올림 (예: 30초 남음 → 1분, 10분 0초 남음 → 10분)
    static long minutesUntil(LocalDateTime now, LocalDateTime start) {
        long seconds = Duration.between(now, start).getSeconds();
        return Math.max(1, (seconds + 59) / 60);
    }

    static String messageOf(TimelineStatus status, Long minutesUntilStart) {
        return switch (status) {
            case UPCOMING -> "공연 시작까지 " + minutesUntilStart + "분 남았습니다";
            case ONGOING -> "공연이 진행 중입니다";
            case ENDED -> "공연이 종료되었습니다";
            case UNSCHEDULED -> "공연 시간이 정해지지 않았습니다";
        };
    }
}
