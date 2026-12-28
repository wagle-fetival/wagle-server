package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.HallOfFameRequest;
import com.wagle.wagleserver.dto.HallOfFameResponse;
import com.wagle.wagleserver.entity.Festival;
import com.wagle.wagleserver.entity.HallOfFame;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.FestivalRepository;
import com.wagle.wagleserver.repository.HallOfFameRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class HallOfFameService {

    private static final int YEAR_MIN = 2000;
    private static final int YEAR_MAX = 2100;
    private static final int TEXT_MAX_LENGTH = 100;
    private static final int DESCRIPTION_MAX_LENGTH = 2000;
    private static final int IMAGE_URL_MAX_LENGTH = 500;

    private final HallOfFameRepository hallOfFameRepository;
    private final FestivalRepository festivalRepository;

    public HallOfFameService(HallOfFameRepository hallOfFameRepository, FestivalRepository festivalRepository) {
        this.hallOfFameRepository = hallOfFameRepository;
        this.festivalRepository = festivalRepository;
    }

    /** 최신 연도, 높은 순위부터. 삭제된 축제라도 기록이 남아 있으면 조회되고, 축제와 기록이 둘 다 없으면 404 */
    public List<HallOfFameResponse> getHallOfFames(Integer year, Long festivalId) {
        if (festivalId != null && !festivalRepository.existsById(festivalId)
                && !hallOfFameRepository.existsByFestivalId(festivalId)) {
            throw new BusinessException(ErrorCode.FESTIVAL_NOT_FOUND);
        }
        return hallOfFameRepository.search(year, festivalId).stream().map(HallOfFameResponse::of).toList();
    }

    /** 명예의 전당 등록 (관리자). 축제 이름은 festivalId로 찾아서 채운다 */
    @Transactional
    public HallOfFameResponse createHallOfFame(HallOfFameRequest request) {
        if (request.festivalId() == null) {
            throw new BusinessException(ErrorCode.MISSING_PARAMETER);
        }
        HallOfFame hallOfFame = new HallOfFame();
        applyFestival(hallOfFame, request.festivalId());
        hallOfFame.setYear(validateYear(request.year()));
        hallOfFame.setRanking(validateRank(request.rank()));
        hallOfFame.setAwardName(validateText(request.awardName()));
        hallOfFame.setTeamName(validateText(request.teamName()));
        hallOfFame.setTitle(validateText(request.title()));
        hallOfFame.setDescription(validateDescription(request.description()));
        hallOfFame.setImageUrl(normalizeImageUrl(request.imageUrl()));
        return HallOfFameResponse.of(hallOfFameRepository.save(hallOfFame));
    }

    /** 명예의 전당 수정 (관리자). 보낸 값만 바꾼다 */
    @Transactional
    public HallOfFameResponse updateHallOfFame(Long id, HallOfFameRequest request) {
        HallOfFame hallOfFame = find(id);
        // 축제가 그대로면 확인하지 않는다. 축제가 삭제된 뒤에도 나머지 값을 고칠 수 있어야 한다
        if (request.festivalId() != null && !request.festivalId().equals(hallOfFame.getFestivalId())) {
            applyFestival(hallOfFame, request.festivalId());
        }
        if (request.year() != null) {
            hallOfFame.setYear(validateYear(request.year()));
        }
        if (request.rank() != null) {
            hallOfFame.setRanking(validateRank(request.rank()));
        }
        if (request.awardName() != null) {
            hallOfFame.setAwardName(validateText(request.awardName()));
        }
        if (request.teamName() != null) {
            hallOfFame.setTeamName(validateText(request.teamName()));
        }
        if (request.title() != null) {
            hallOfFame.setTitle(validateText(request.title()));
        }
        if (request.description() != null) {
            hallOfFame.setDescription(validateDescription(request.description()));
        }
        if (request.imageUrl() != null) {
            hallOfFame.setImageUrl(normalizeImageUrl(request.imageUrl()));
        }
        // 바로 반영해야 응답의 updatedAt이 새 값으로 나간다
        return HallOfFameResponse.of(hallOfFameRepository.saveAndFlush(hallOfFame));
    }

    /** 명예의 전당 삭제 (관리자) */
    @Transactional
    public void deleteHallOfFame(Long id) {
        hallOfFameRepository.delete(find(id));
    }

    private HallOfFame find(Long id) {
        return hallOfFameRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.HALL_OF_FAME_NOT_FOUND));
    }

    private void applyFestival(HallOfFame hallOfFame, Long festivalId) {
        Festival festival = festivalRepository.findById(festivalId)
                .orElseThrow(() -> new BusinessException(ErrorCode.FESTIVAL_NOT_FOUND));
        hallOfFame.setFestivalId(festivalId);
        hallOfFame.setFestivalName(festival.getName());
    }

    private Integer validateYear(Integer year) {
        if (year == null || year < YEAR_MIN || year > YEAR_MAX) {
            throw new BusinessException(ErrorCode.HALL_OF_FAME_YEAR_INVALID);
        }
        return year;
    }

    // 공동 수상이 있을 수 있어 같은 순위는 허용한다
    private Integer validateRank(Integer rank) {
        if (rank == null || rank < 1) {
            throw new BusinessException(ErrorCode.HALL_OF_FAME_RANK_INVALID);
        }
        return rank;
    }

    private String validateText(String text) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty() || trimmed.length() > TEXT_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.HALL_OF_FAME_TEXT_INVALID);
        }
        return trimmed;
    }

    private String validateDescription(String description) {
        String trimmed = description == null ? "" : description.trim();
        if (trimmed.isEmpty() || trimmed.length() > DESCRIPTION_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.HALL_OF_FAME_DESCRIPTION_INVALID);
        }
        return trimmed;
    }

    private String normalizeImageUrl(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return null;
        }
        String trimmed = imageUrl.trim();
        if (trimmed.length() > IMAGE_URL_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.HALL_OF_FAME_IMAGE_URL_TOO_LONG);
        }
        return trimmed;
    }
}
