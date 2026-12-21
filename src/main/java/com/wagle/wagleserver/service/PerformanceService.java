package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.PerformanceCreateRequest;
import com.wagle.wagleserver.dto.PerformanceUpdateRequest;
import com.wagle.wagleserver.dto.PerformanceDeleteRequest;
import com.wagle.wagleserver.dto.PerformanceResponse;
import com.wagle.wagleserver.entity.Location;
import com.wagle.wagleserver.entity.Performance;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.LocationRepository;
import com.wagle.wagleserver.repository.PerformanceRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PerformanceService {

    private static final int GENRE_MAX_LENGTH = 50;

    private final PerformanceRepository performanceRepository;
    private final LocationRepository locationRepository;

    public PerformanceService(PerformanceRepository performanceRepository,
                              LocationRepository locationRepository) {
        this.performanceRepository = performanceRepository;
        this.locationRepository = locationRepository;
    }

    /** 공연 1건을 위치 이름이 포함된 응답으로 변환 */
    public PerformanceResponse toResponse(Performance performance) {
        String locationName = performance.getLocationId() == null ? null
                : locationRepository.findById(performance.getLocationId()).map(Location::getName).orElse(null);
        return PerformanceResponse.of(performance, locationName);
    }

    /** 공연 목록 변환. 위치는 한 번에 조회해서 N+1 쿼리를 피한다 */
    public List<PerformanceResponse> toResponses(List<Performance> performances) {
        Map<Long, String> locationNames = locationRepository.findAll().stream()
                .collect(Collectors.toMap(Location::getId, Location::getName));
        return performances.stream()
                .map(p -> PerformanceResponse.of(p,
                        p.getLocationId() == null ? null : locationNames.get(p.getLocationId())))
                .toList();
    }

    public Performance createPerformance(PerformanceCreateRequest request, Long loginUserId) {
        Performance performance = new Performance();
        performance.setFestivalId(request.getFestivalId());
        performance.setUserId(loginUserId); // body의 userId는 무시하고 세션 유저 사용
        performance.setLocationId(request.getLocationId());
        performance.setPerformer(request.getPerformer());
        performance.setGenre(normalizeGenre(request.getGenre()));
        performance.setDescription(request.getDescription());
        performance.setStartTime(request.getStartTime());
        performance.setEndTime(request.getEndTime());
        performance.setPassword(request.getPassword());

        return performanceRepository.save(performance);
    }

    /** festivalId가 없으면 전체 공연 */
    public List<Performance> getPerformances(Long festivalId) {
        return festivalId == null
                ? performanceRepository.findAll()
                : performanceRepository.findByFestivalId(festivalId);
    }

    public Optional<Performance> getPerformance(Long performanceId) {
        return performanceRepository.findById(performanceId);
    }

    public Performance updatePerformance(Long performanceId, PerformanceUpdateRequest request, Long loginUserId) {
        Performance performance = performanceRepository.findById(performanceId)
                .orElseThrow(() -> new RuntimeException("공연을 찾을 수 없습니다."));

        if (!performance.getUserId().equals(loginUserId)) {
            throw new RuntimeException("본인이 등록한 공연만 수정할 수 있습니다.");
        }

        if (!performance.getPassword().equals(request.getPassword())) {
            throw new RuntimeException("비밀번호가 일치하지 않습니다.");
        }

        if (request.getPerformer() != null && !request.getPerformer().isBlank()) {
            performance.setPerformer(request.getPerformer());
        }
        if (request.getGenre() != null && !request.getGenre().isBlank()) {
            performance.setGenre(normalizeGenre(request.getGenre()));
        }
        if (request.getDescription() != null && !request.getDescription().isBlank()) {
            performance.setDescription(request.getDescription());
        }
        if (request.getStartTime() != null) {
            performance.setStartTime(request.getStartTime());
        }
        if (request.getEndTime() != null) {
            performance.setEndTime(request.getEndTime());
        }

        return performanceRepository.save(performance);
    }

    public void deletePerformance(Long performanceId, PerformanceDeleteRequest request, Long loginUserId) {
        Performance performance = performanceRepository.findById(performanceId)
                .orElseThrow(() -> new RuntimeException("공연을 찾을 수 없습니다."));

        if (!performance.getUserId().equals(loginUserId)) {
            throw new RuntimeException("본인이 등록한 공연만 삭제할 수 있습니다.");
        }

        if (!performance.getPassword().equals(request.getPassword())) {
            throw new RuntimeException("비밀번호가 일치하지 않습니다.");
        }

        performanceRepository.delete(performance);
    }

    // 장르는 자유 문자열(앞뒤 공백 제거), 비어 있으면 null, 50자 초과면 INVALID_GENRE_LENGTH
    private String normalizeGenre(String genre) {
        if (genre == null || genre.isBlank()) {
            return null;
        }
        String trimmed = genre.trim();
        if (trimmed.length() > GENRE_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_GENRE_LENGTH);
        }
        return trimmed;
    }
}