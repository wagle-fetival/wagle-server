package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.BracketNode;
import com.wagle.wagleserver.dto.SportBracketRequest;
import com.wagle.wagleserver.dto.SportBracketResponse;
import com.wagle.wagleserver.entity.SportBracket;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.FestivalRepository;
import com.wagle.wagleserver.repository.SportBracketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Service
public class SportBracketService {

    public static final int MAX_DEPTH = 7; // 맨 위 칸 포함 7단계 = 64팀
    private static final int SPORT_MAX_LENGTH = 50;
    private static final int TEAM_MAX_LENGTH = 50;

    private final SportBracketRepository sportBracketRepository;
    private final FestivalRepository festivalRepository;
    private final ObjectMapper objectMapper;

    public SportBracketService(SportBracketRepository sportBracketRepository,
                               FestivalRepository festivalRepository,
                               ObjectMapper objectMapper) {
        this.sportBracketRepository = sportBracketRepository;
        this.festivalRepository = festivalRepository;
        this.objectMapper = objectMapper;
    }

    public List<SportBracketResponse> getBrackets(Long festivalId) {
        assertFestivalExists(festivalId);
        return sportBracketRepository.findByFestivalIdOrderByIdAsc(festivalId).stream()
                .map(this::toResponse)
                .toList();
    }

    /** 대진표 등록 (관리자) */
    @Transactional
    public SportBracketResponse createBracket(Long festivalId, SportBracketRequest request) {
        assertFestivalExists(festivalId);
        SportBracket bracket = new SportBracket();
        bracket.setFestivalId(festivalId);
        return save(bracket, request);
    }

    /** 대진표 수정 (관리자). 종목과 대진표 전체를 바꾼다 */
    @Transactional
    public SportBracketResponse updateBracket(Long festivalId, Long bracketId, SportBracketRequest request) {
        return save(find(festivalId, bracketId), request);
    }

    /** 대진표 삭제 (관리자) */
    @Transactional
    public void deleteBracket(Long festivalId, Long bracketId) {
        sportBracketRepository.delete(find(festivalId, bracketId));
    }

    private SportBracketResponse save(SportBracket bracket, SportBracketRequest request) {
        bracket.setSport(validateSport(request.sport()));
        if (request.root() == null) {
            throw new BusinessException(ErrorCode.BRACKET_ROOT_REQUIRED);
        }
        bracket.setRoot(objectMapper.writeValueAsString(normalize(request.root(), 1)));
        return toResponse(sportBracketRepository.save(bracket));
    }

    private SportBracketResponse toResponse(SportBracket bracket) {
        return new SportBracketResponse(bracket.getId(), bracket.getSport(),
                objectMapper.readValue(bracket.getRoot(), BracketNode.class));
    }

    private void assertFestivalExists(Long festivalId) {
        if (!festivalRepository.existsById(festivalId)) {
            throw new BusinessException(ErrorCode.FESTIVAL_NOT_FOUND);
        }
    }

    // 다른 축제의 대진표 id면 없는 것으로 본다
    private SportBracket find(Long festivalId, Long bracketId) {
        assertFestivalExists(festivalId);
        return sportBracketRepository.findByIdAndFestivalId(bracketId, festivalId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BRACKET_NOT_FOUND));
    }

    private String validateSport(String sport) {
        String trimmed = sport == null ? "" : sport.trim();
        if (trimmed.isEmpty() || trimmed.length() > SPORT_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.BRACKET_SPORT_INVALID);
        }
        return trimmed;
    }

    /** 칸을 아래까지 검사하고 팀 이름 공백을 정리한다. 깊이를 먼저 확인해 너무 깊은 입력은 더 내려가지 않는다 */
    private BracketNode normalize(BracketNode node, int depth) {
        if (depth > MAX_DEPTH) {
            throw new BusinessException(ErrorCode.BRACKET_TOO_DEEP);
        }
        String team = normalizeTeam(node.team());
        List<BracketNode> children = node.children();
        if (children == null) {
            return new BracketNode(team, null);
        }
        if (children.size() != 2 || children.get(0) == null || children.get(1) == null) {
            throw new BusinessException(ErrorCode.BRACKET_CHILDREN_INVALID);
        }
        BracketNode left = normalize(children.get(0), depth + 1);
        BracketNode right = normalize(children.get(1), depth + 1);
        if (team != null && !team.equals(left.team()) && !team.equals(right.team())) {
            throw new BusinessException(ErrorCode.BRACKET_TEAM_MISMATCH);
        }
        return new BracketNode(team, List.of(left, right));
    }

    // 빈 문자열은 아직 정해지지 않은 팀(null)으로 본다
    private String normalizeTeam(String team) {
        if (team == null || team.isBlank()) {
            return null;
        }
        String trimmed = team.trim();
        if (trimmed.length() > TEAM_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.BRACKET_TEAM_NAME_TOO_LONG);
        }
        return trimmed;
    }
}
