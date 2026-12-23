package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.BracketNode;
import com.wagle.wagleserver.dto.SportBracketRequest;
import com.wagle.wagleserver.dto.SportBracketResponse;
import com.wagle.wagleserver.entity.SportBracket;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.FestivalRepository;
import com.wagle.wagleserver.repository.SportBracketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SportBracketServiceTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().build();
    private SportBracketRepository sportBracketRepository;
    private SportBracketService sportBracketService;

    @BeforeEach
    void setUp() {
        sportBracketRepository = mock(SportBracketRepository.class);
        FestivalRepository festivalRepository = mock(FestivalRepository.class);
        sportBracketService = new SportBracketService(sportBracketRepository, festivalRepository, objectMapper);
        when(festivalRepository.existsById(1L)).thenReturn(true);
        when(sportBracketRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void 응답_JSON은_프론트_타입과_같다_맨_아래_칸에는_children이_없고_team_null은_남는다() {
        SportBracketResponse response = create(node(null, leaf(" 1반 "), leaf("2반")));

        assertThat(objectMapper.readTree(objectMapper.writeValueAsString(response))).isEqualTo(objectMapper.readTree("""
                {"id":null,"sport":"축구","root":{"team":null,"children":[{"team":"1반"},{"team":"2반"}]}}
                """));
    }

    @Test
    void 이긴_팀이_위_칸으로_올라간_대진표_허용() {
        BracketNode root = node("1반", node("1반", leaf("1반"), leaf("2반")), node(null, leaf("3반"), leaf(null)));

        assertThat(create(root).root()).isEqualTo(root);
    }

    @Test
    void children은_정확히_2개여야_한다() {
        assertError(new BracketNode(null, List.of()), ErrorCode.BRACKET_CHILDREN_INVALID);
        assertError(node(null, leaf("1반")), ErrorCode.BRACKET_CHILDREN_INVALID);
        assertError(node(null, leaf("1반"), leaf("2반"), leaf("3반")), ErrorCode.BRACKET_CHILDREN_INVALID);
        assertError(node(null, leaf("1반"), null), ErrorCode.BRACKET_CHILDREN_INVALID);
        verify(sportBracketRepository, never()).save(any());
    }

    @Test
    void 위_칸의_팀이_아래_두_칸에_없으면_거부() {
        assertError(node("3반", leaf("1반"), leaf("2반")), ErrorCode.BRACKET_TEAM_MISMATCH);
        // 바로 아래 칸이 아직 비어 있으면 손자 칸의 팀이라도 올라올 수 없다
        assertError(node("1반", node(null, leaf("1반"), leaf("2반")), leaf("3반")), ErrorCode.BRACKET_TEAM_MISMATCH);
        assertError(node(null, node("9반", leaf("1반"), leaf("2반")), leaf("3반")), ErrorCode.BRACKET_TEAM_MISMATCH);
    }

    @Test
    void 깊이_7단계까지_허용_8단계는_거부() {
        assertThat(create(tree(7)).root()).isEqualTo(tree(7));
        assertError(tree(8), ErrorCode.BRACKET_TOO_DEEP);
    }

    @Test
    void 종목과_root와_팀_이름_검사() {
        assertError(() -> sportBracketService.createBracket(1L, new SportBracketRequest(" ", leaf("1반"))),
                ErrorCode.BRACKET_SPORT_INVALID);
        assertError(() -> sportBracketService.createBracket(1L, new SportBracketRequest("a".repeat(51), leaf("1반"))),
                ErrorCode.BRACKET_SPORT_INVALID);
        assertError((BracketNode) null, ErrorCode.BRACKET_ROOT_REQUIRED);
        assertError(leaf("a".repeat(51)), ErrorCode.BRACKET_TEAM_NAME_TOO_LONG);
    }

    @Test
    void 저장된_대진표_조회() {
        when(sportBracketRepository.findByFestivalIdOrderByIdAsc(1L)).thenReturn(List.of(saved()));

        assertThat(sportBracketService.getBrackets(1L))
                .containsExactly(new SportBracketResponse(5L, "농구", leaf("1반")));
    }

    @Test
    void 수정하면_종목과_대진표가_통째로_바뀐다() {
        when(sportBracketRepository.findByIdAndFestivalId(5L, 1L)).thenReturn(Optional.of(saved()));

        SportBracketResponse response = sportBracketService.updateBracket(1L, 5L,
                new SportBracketRequest("축구", leaf("2반")));

        assertThat(response).isEqualTo(new SportBracketResponse(5L, "축구", leaf("2반")));
    }

    @Test
    void 삭제() {
        SportBracket bracket = saved();
        when(sportBracketRepository.findByIdAndFestivalId(5L, 1L)).thenReturn(Optional.of(bracket));

        sportBracketService.deleteBracket(1L, 5L);

        verify(sportBracketRepository).delete(bracket);
    }

    @Test
    void 없는_축제와_없는_대진표() {
        assertError(() -> sportBracketService.getBrackets(99L), ErrorCode.FESTIVAL_NOT_FOUND);
        assertError(() -> sportBracketService.createBracket(99L, new SportBracketRequest("축구", leaf("1반"))),
                ErrorCode.FESTIVAL_NOT_FOUND);
        assertError(() -> sportBracketService.deleteBracket(99L, 5L), ErrorCode.FESTIVAL_NOT_FOUND);
        assertError(() -> sportBracketService.deleteBracket(1L, 999L), ErrorCode.BRACKET_NOT_FOUND);
        assertError(() -> sportBracketService.updateBracket(1L, 999L, new SportBracketRequest("축구", leaf("1반"))),
                ErrorCode.BRACKET_NOT_FOUND);
    }

    private SportBracketResponse create(BracketNode root) {
        return sportBracketService.createBracket(1L, new SportBracketRequest("축구", root));
    }

    private void assertError(BracketNode root, ErrorCode expected) {
        assertError(() -> create(root), expected);
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }

    private BracketNode leaf(String team) {
        return new BracketNode(team, null);
    }

    private BracketNode node(String team, BracketNode... children) {
        return new BracketNode(team, Arrays.asList(children));
    }

    private BracketNode tree(int depth) {
        return depth == 1 ? leaf("팀") : node(null, tree(depth - 1), tree(depth - 1));
    }

    private SportBracket saved() {
        SportBracket bracket = new SportBracket();
        bracket.setId(5L);
        bracket.setFestivalId(1L);
        bracket.setSport("농구");
        bracket.setRoot("{\"team\":\"1반\"}");
        return bracket;
    }
}
