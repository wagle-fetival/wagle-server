package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.FestivalTeamRequest;
import com.wagle.wagleserver.dto.FestivalTeamResponse;
import com.wagle.wagleserver.entity.FestivalTeam;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.FestivalRepository;
import com.wagle.wagleserver.repository.FestivalTeamRepository;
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

class FestivalTeamServiceTest {

    private FestivalTeamRepository festivalTeamRepository;
    private FestivalTeamService festivalTeamService;

    @BeforeEach
    void setUp() {
        festivalTeamRepository = mock(FestivalTeamRepository.class);
        FestivalRepository festivalRepository = mock(FestivalRepository.class);
        festivalTeamService = new FestivalTeamService(festivalTeamRepository, festivalRepository);
        when(festivalRepository.existsById(1L)).thenReturn(true);
        when(festivalTeamRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(festivalTeamRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void 등록시_공백제거_선택값은_비어_있으면_null() {
        FestivalTeamResponse response = festivalTeamService.createTeam(1L,
                new FestivalTeamRequest(" 와글팀 ", " 소개 ", " 김와글 외 3명 ", " "));

        assertThat(response.festivalId()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("와글팀");
        assertThat(response.description()).isEqualTo("소개");
        assertThat(response.members()).isEqualTo("김와글 외 3명");
        assertThat(response.imageUrl()).isNull();
    }

    @Test
    void 잘못된_입력은_거부() {
        assertCreateError(new FestivalTeamRequest(" ", "소개", null, null), ErrorCode.TEAM_NAME_INVALID);
        assertCreateError(new FestivalTeamRequest("a".repeat(101), "소개", null, null), ErrorCode.TEAM_NAME_INVALID);
        assertCreateError(new FestivalTeamRequest("팀", null, null, null), ErrorCode.TEAM_DESCRIPTION_INVALID);
        assertCreateError(new FestivalTeamRequest("팀", "a".repeat(2001), null, null), ErrorCode.TEAM_DESCRIPTION_INVALID);
        assertCreateError(new FestivalTeamRequest("팀", "소개", "a".repeat(501), null), ErrorCode.TEAM_MEMBERS_TOO_LONG);
        assertCreateError(new FestivalTeamRequest("팀", "소개", null, "a".repeat(501)), ErrorCode.TEAM_IMAGE_URL_TOO_LONG);
        verify(festivalTeamRepository, never()).save(any());
    }

    @Test
    void 검색어는_소문자_LIKE_패턴으로_바꾸고_특수문자를_이스케이프() {
        when(festivalTeamRepository.search(1L, "%ai!_100!%!!%")).thenReturn(List.of(saved()));

        assertThat(festivalTeamService.getTeams(1L, " AI_100%! ")).hasSize(1);
    }

    @Test
    void 빈_검색어는_전체_조회() {
        festivalTeamService.getTeams(1L, "  ");

        verify(festivalTeamRepository).search(1L, null);
    }

    @Test
    void 수정은_보낸_값만_바꾸고_빈_문자열은_선택값을_지운다() {
        when(festivalTeamRepository.findByIdAndFestivalId(5L, 1L)).thenReturn(Optional.of(saved()));

        FestivalTeamResponse response = festivalTeamService.updateTeam(1L, 5L,
                new FestivalTeamRequest("새 이름", null, "", null));

        assertThat(response.name()).isEqualTo("새 이름");
        assertThat(response.description()).isEqualTo("소개");
        assertThat(response.members()).isNull();
        assertThat(response.imageUrl()).isEqualTo("/old.png");
    }

    @Test
    void 수정시_이름을_빈_값으로_바꿀_수_없다() {
        when(festivalTeamRepository.findByIdAndFestivalId(5L, 1L)).thenReturn(Optional.of(saved()));

        assertError(() -> festivalTeamService.updateTeam(1L, 5L, new FestivalTeamRequest("", null, null, null)),
                ErrorCode.TEAM_NAME_INVALID);
    }

    @Test
    void 삭제() {
        FestivalTeam team = saved();
        when(festivalTeamRepository.findByIdAndFestivalId(5L, 1L)).thenReturn(Optional.of(team));

        festivalTeamService.deleteTeam(1L, 5L);

        verify(festivalTeamRepository).delete(team);
    }

    @Test
    void 없는_축제와_없는_팀() {
        FestivalTeamRequest request = new FestivalTeamRequest("팀", "소개", null, null);
        assertError(() -> festivalTeamService.getTeams(99L, null), ErrorCode.FESTIVAL_NOT_FOUND);
        assertError(() -> festivalTeamService.createTeam(99L, request), ErrorCode.FESTIVAL_NOT_FOUND);
        assertError(() -> festivalTeamService.updateTeam(1L, 999L, request), ErrorCode.TEAM_NOT_FOUND);
        assertError(() -> festivalTeamService.deleteTeam(1L, 999L), ErrorCode.TEAM_NOT_FOUND);
    }

    private void assertCreateError(FestivalTeamRequest request, ErrorCode expected) {
        assertError(() -> festivalTeamService.createTeam(1L, request), expected);
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }

    private FestivalTeam saved() {
        FestivalTeam team = new FestivalTeam();
        team.setId(5L);
        team.setFestivalId(1L);
        team.setName("와글팀");
        team.setDescription("소개");
        team.setMembers("김와글 외 3명");
        team.setImageUrl("/old.png");
        return team;
    }
}
