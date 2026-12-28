package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.FestivalTeamRequest;
import com.wagle.wagleserver.dto.FestivalTeamResponse;
import com.wagle.wagleserver.entity.FestivalTeam;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.FestivalRepository;
import com.wagle.wagleserver.repository.FestivalTeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FestivalTeamService {

    private static final int NAME_MAX_LENGTH = 100;
    private static final int DESCRIPTION_MAX_LENGTH = 2000;
    private static final int MEMBERS_MAX_LENGTH = 500;
    private static final int IMAGE_URL_MAX_LENGTH = 500;

    private final FestivalTeamRepository festivalTeamRepository;
    private final FestivalRepository festivalRepository;

    public FestivalTeamService(FestivalTeamRepository festivalTeamRepository, FestivalRepository festivalRepository) {
        this.festivalTeamRepository = festivalTeamRepository;
        this.festivalRepository = festivalRepository;
    }

    /** 참가 팀 조회 (등록 순). keyword가 있으면 팀 이름과 소개에서 찾는다 */
    public List<FestivalTeamResponse> getTeams(Long festivalId, String keyword) {
        assertFestivalExists(festivalId);
        String keywordPattern = null;
        if (keyword != null && !keyword.isBlank()) {
            String escaped = keyword.trim().toLowerCase()
                    .replace("!", "!!")
                    .replace("%", "!%")
                    .replace("_", "!_");
            keywordPattern = "%" + escaped + "%";
        }
        return festivalTeamRepository.search(festivalId, keywordPattern).stream()
                .map(FestivalTeamResponse::of)
                .toList();
    }

    /** 참가 팀 등록 (관리자) */
    @Transactional
    public FestivalTeamResponse createTeam(Long festivalId, FestivalTeamRequest request) {
        assertFestivalExists(festivalId);
        FestivalTeam team = new FestivalTeam();
        team.setFestivalId(festivalId);
        team.setName(validateName(request.name()));
        team.setDescription(validateDescription(request.description()));
        team.setMembers(normalizeOptional(request.members(), MEMBERS_MAX_LENGTH, ErrorCode.TEAM_MEMBERS_TOO_LONG));
        team.setImageUrl(normalizeOptional(request.imageUrl(), IMAGE_URL_MAX_LENGTH, ErrorCode.TEAM_IMAGE_URL_TOO_LONG));
        return FestivalTeamResponse.of(festivalTeamRepository.save(team));
    }

    /** 참가 팀 수정 (관리자). 보낸 값만 바꾼다 */
    @Transactional
    public FestivalTeamResponse updateTeam(Long festivalId, Long teamId, FestivalTeamRequest request) {
        FestivalTeam team = find(festivalId, teamId);
        if (request.name() != null) {
            team.setName(validateName(request.name()));
        }
        if (request.description() != null) {
            team.setDescription(validateDescription(request.description()));
        }
        if (request.members() != null) {
            team.setMembers(normalizeOptional(request.members(), MEMBERS_MAX_LENGTH, ErrorCode.TEAM_MEMBERS_TOO_LONG));
        }
        if (request.imageUrl() != null) {
            team.setImageUrl(normalizeOptional(request.imageUrl(), IMAGE_URL_MAX_LENGTH, ErrorCode.TEAM_IMAGE_URL_TOO_LONG));
        }
        // 바로 반영해야 응답의 updatedAt이 새 값으로 나간다
        return FestivalTeamResponse.of(festivalTeamRepository.saveAndFlush(team));
    }

    /** 참가 팀 삭제 (관리자) */
    @Transactional
    public void deleteTeam(Long festivalId, Long teamId) {
        festivalTeamRepository.delete(find(festivalId, teamId));
    }

    private void assertFestivalExists(Long festivalId) {
        if (!festivalRepository.existsById(festivalId)) {
            throw new BusinessException(ErrorCode.FESTIVAL_NOT_FOUND);
        }
    }

    // 다른 축제의 팀 id면 없는 것으로 본다
    private FestivalTeam find(Long festivalId, Long teamId) {
        assertFestivalExists(festivalId);
        return festivalTeamRepository.findByIdAndFestivalId(teamId, festivalId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TEAM_NOT_FOUND));
    }

    private String validateName(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty() || trimmed.length() > NAME_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.TEAM_NAME_INVALID);
        }
        return trimmed;
    }

    private String validateDescription(String description) {
        String trimmed = description == null ? "" : description.trim();
        if (trimmed.isEmpty() || trimmed.length() > DESCRIPTION_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.TEAM_DESCRIPTION_INVALID);
        }
        return trimmed;
    }

    // 선택 값: 비어 있으면 null
    private String normalizeOptional(String value, int maxLength, ErrorCode tooLong) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new BusinessException(tooLong);
        }
        return trimmed;
    }
}
