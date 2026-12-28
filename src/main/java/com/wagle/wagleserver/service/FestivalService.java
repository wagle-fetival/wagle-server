package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.FestivalCreateRequest;
import com.wagle.wagleserver.dto.FestivalUpdateRequest;
import com.wagle.wagleserver.entity.Festival;
import com.wagle.wagleserver.repository.FestivalRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class FestivalService {

    private final FestivalRepository festivalRepository;

    public FestivalService(FestivalRepository festivalRepository) {
        this.festivalRepository = festivalRepository;
    }

    public Festival createFestival(FestivalCreateRequest request, Long loginUserId) {
        Festival festival = new Festival();
        festival.setUserId(loginUserId);
        festival.setName(request.getName());
        festival.setYear(request.getYear());
        festival.setStartDate(request.getStartDate());
        festival.setEndDate(request.getEndDate());
        festival.setDescription(request.getDescription());
        // 관리자 전용이 된 뒤로 확인하지 않는 값. 컬럼이 NOT NULL이라 없으면 빈 문자열로 저장
        festival.setPassword(request.getPassword() == null ? "" : request.getPassword());

        return festivalRepository.save(festival);
    }

    /** 축제 조회 (등록 순). name은 부분 일치, year는 정확히 일치. 없는 조건은 무시한다 */
    public List<Festival> getFestivals(String name, Integer year) {
        String namePattern = null;
        if (name != null && !name.isBlank()) {
            String escaped = name.trim().toLowerCase()
                    .replace("!", "!!")
                    .replace("%", "!%")
                    .replace("_", "!_");
            namePattern = "%" + escaped + "%";
        }
        return festivalRepository.search(namePattern, year);
    }

    public Optional<Festival> getFestival(Long festivalId) {
        return festivalRepository.findById(festivalId);
    }

    public Festival updateFestival(Long festivalId, FestivalUpdateRequest request) {
        Festival festival = festivalRepository.findById(festivalId)
                .orElseThrow(() -> new RuntimeException("축제를 찾을 수 없습니다."));

        if (request.getName() != null && !request.getName().isBlank()) {
            festival.setName(request.getName());
        }
        if (request.getYear() != null) {
            festival.setYear(request.getYear());
        }
        if (request.getStartDate() != null) {
            festival.setStartDate(request.getStartDate());
        }
        if (request.getEndDate() != null) {
            festival.setEndDate(request.getEndDate());
        }
        if (request.getDescription() != null && !request.getDescription().isBlank()) {
            festival.setDescription(request.getDescription());
        }

        return festivalRepository.save(festival);
    }

    public void deleteFestival(Long festivalId) {
        Festival festival = festivalRepository.findById(festivalId)
                .orElseThrow(() -> new RuntimeException("축제를 찾을 수 없습니다."));

        festivalRepository.delete(festival);
    }
}