package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.HallOfFameRequest;
import com.wagle.wagleserver.dto.HallOfFameResponse;
import com.wagle.wagleserver.entity.Festival;
import com.wagle.wagleserver.entity.HallOfFame;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.FestivalRepository;
import com.wagle.wagleserver.repository.HallOfFameRepository;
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

class HallOfFameServiceTest {

    private HallOfFameRepository hallOfFameRepository;
    private FestivalRepository festivalRepository;
    private HallOfFameService hallOfFameService;

    @BeforeEach
    void setUp() {
        hallOfFameRepository = mock(HallOfFameRepository.class);
        festivalRepository = mock(FestivalRepository.class);
        hallOfFameService = new HallOfFameService(hallOfFameRepository, festivalRepository);
        when(hallOfFameRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(hallOfFameRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(festivalRepository.findById(1L)).thenReturn(Optional.of(festival("와글 축제")));
        when(festivalRepository.existsById(1L)).thenReturn(true);
    }

    @Test
    void 등록시_축제_이름을_festivalId로_찾아_채운다() {
        HallOfFameResponse response = hallOfFameService.createHallOfFame(request(1L, 2026, 1, " 대상 ", " "));

        assertThat(response.festivalName()).isEqualTo("와글 축제");
        assertThat(response.awardName()).isEqualTo("대상");
        assertThat(response.rank()).isEqualTo(1);
        assertThat(response.imageUrl()).isNull();
    }

    @Test
    void 없는_축제로_등록하면_FESTIVAL_NOT_FOUND() {
        assertError(() -> hallOfFameService.createHallOfFame(request(99L, 2026, 1, "대상", null)),
                ErrorCode.FESTIVAL_NOT_FOUND);
        verify(hallOfFameRepository, never()).save(any());
    }

    @Test
    void 잘못된_입력은_거부() {
        assertError(() -> hallOfFameService.createHallOfFame(request(null, 2026, 1, "대상", null)),
                ErrorCode.MISSING_PARAMETER);
        assertError(() -> hallOfFameService.createHallOfFame(request(1L, null, 1, "대상", null)),
                ErrorCode.HALL_OF_FAME_YEAR_INVALID);
        assertError(() -> hallOfFameService.createHallOfFame(request(1L, 1999, 1, "대상", null)),
                ErrorCode.HALL_OF_FAME_YEAR_INVALID);
        assertError(() -> hallOfFameService.createHallOfFame(request(1L, 2026, 0, "대상", null)),
                ErrorCode.HALL_OF_FAME_RANK_INVALID);
        assertError(() -> hallOfFameService.createHallOfFame(request(1L, 2026, 1, " ", null)),
                ErrorCode.HALL_OF_FAME_TEXT_INVALID);
        assertError(() -> hallOfFameService.createHallOfFame(request(1L, 2026, 1, "a".repeat(101), null)),
                ErrorCode.HALL_OF_FAME_TEXT_INVALID);
        assertError(() -> hallOfFameService.createHallOfFame(request(1L, 2026, 1, "대상", "a".repeat(501))),
                ErrorCode.HALL_OF_FAME_IMAGE_URL_TOO_LONG);
        assertError(() -> hallOfFameService.createHallOfFame(
                        new HallOfFameRequest(1L, 2026, 1, "대상", "팀", "제목", null, null)),
                ErrorCode.HALL_OF_FAME_DESCRIPTION_INVALID);
    }

    @Test
    void 삭제된_축제라도_기록이_있으면_조회된다() {
        when(hallOfFameRepository.existsByFestivalId(7L)).thenReturn(true);
        when(hallOfFameRepository.search(null, 7L)).thenReturn(List.of(saved(7L, "지난 축제")));

        assertThat(hallOfFameService.getHallOfFames(null, 7L))
                .extracting(HallOfFameResponse::festivalName).containsExactly("지난 축제");
    }

    @Test
    void 축제와_기록이_둘_다_없으면_FESTIVAL_NOT_FOUND() {
        assertError(() -> hallOfFameService.getHallOfFames(null, 99L), ErrorCode.FESTIVAL_NOT_FOUND);
    }

    @Test
    void 축제는_있고_기록이_없으면_빈_목록() {
        assertThat(hallOfFameService.getHallOfFames(2026, 1L)).isEmpty();
    }

    @Test
    void 수정은_보낸_값만_바꾸고_축제가_삭제됐어도_가능하다() {
        when(hallOfFameRepository.findById(3L)).thenReturn(Optional.of(saved(7L, "지난 축제")));

        HallOfFameResponse response = hallOfFameService.updateHallOfFame(3L,
                new HallOfFameRequest(7L, null, 2, null, null, null, null, ""));

        assertThat(response.rank()).isEqualTo(2);
        assertThat(response.festivalName()).isEqualTo("지난 축제");
        assertThat(response.title()).isEqualTo("제목");
        assertThat(response.imageUrl()).isNull();
    }

    @Test
    void 다른_축제로_바꾸면_축제_이름도_바뀐다() {
        when(hallOfFameRepository.findById(3L)).thenReturn(Optional.of(saved(7L, "지난 축제")));

        HallOfFameResponse response = hallOfFameService.updateHallOfFame(3L,
                new HallOfFameRequest(1L, null, null, null, null, null, null, null));

        assertThat(response.festivalId()).isEqualTo(1L);
        assertThat(response.festivalName()).isEqualTo("와글 축제");
        assertThat(response.imageUrl()).isEqualTo("/old.png");
    }

    @Test
    void 삭제() {
        HallOfFame hallOfFame = saved(1L, "와글 축제");
        when(hallOfFameRepository.findById(3L)).thenReturn(Optional.of(hallOfFame));

        hallOfFameService.deleteHallOfFame(3L);

        verify(hallOfFameRepository).delete(hallOfFame);
    }

    @Test
    void 없는_id는_HALL_OF_FAME_NOT_FOUND() {
        assertError(() -> hallOfFameService.deleteHallOfFame(999L), ErrorCode.HALL_OF_FAME_NOT_FOUND);
        assertError(() -> hallOfFameService.updateHallOfFame(999L, request(1L, 2026, 1, "대상", null)),
                ErrorCode.HALL_OF_FAME_NOT_FOUND);
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }

    private HallOfFameRequest request(Long festivalId, Integer year, Integer rank, String awardName, String imageUrl) {
        return new HallOfFameRequest(festivalId, year, rank, awardName, "팀", "제목", "설명", imageUrl);
    }

    private HallOfFame saved(Long festivalId, String festivalName) {
        HallOfFame hallOfFame = new HallOfFame();
        hallOfFame.setId(3L);
        hallOfFame.setFestivalId(festivalId);
        hallOfFame.setFestivalName(festivalName);
        hallOfFame.setYear(2025);
        hallOfFame.setRanking(1);
        hallOfFame.setAwardName("대상");
        hallOfFame.setTeamName("팀");
        hallOfFame.setTitle("제목");
        hallOfFame.setDescription("설명");
        hallOfFame.setImageUrl("/old.png");
        return hallOfFame;
    }

    private Festival festival(String name) {
        Festival festival = new Festival();
        festival.setId(1L);
        festival.setName(name);
        return festival;
    }
}
