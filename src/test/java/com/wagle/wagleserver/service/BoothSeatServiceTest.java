package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.BoothSeatResponse;
import com.wagle.wagleserver.entity.Booth;
import com.wagle.wagleserver.entity.BoothSeat;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.BoothRepository;
import com.wagle.wagleserver.repository.BoothSeatRepository;
import com.wagle.wagleserver.repository.FestivalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BoothSeatServiceTest {

    private static final Long FESTIVAL = 1L;
    private static final Long BOOTH = 10L;
    private static final Long OWNER = 1L;
    private static final Long OTHER = 2L;
    private static final Long ADMIN = 100L;

    private BoothSeatRepository seatRepository;
    private BoothRepository boothRepository;
    private BoothSeatService service;
    private Booth booth;

    @BeforeEach
    void setUp() {
        seatRepository = mock(BoothSeatRepository.class);
        boothRepository = mock(BoothRepository.class);
        FestivalRepository festivalRepository = mock(FestivalRepository.class);
        when(festivalRepository.existsById(FESTIVAL)).thenReturn(true);
        AdminGuard adminGuard = mock(AdminGuard.class);
        when(adminGuard.isAdmin(ADMIN)).thenReturn(true);
        service = new BoothSeatService(seatRepository, boothRepository, festivalRepository, adminGuard);

        booth = new Booth();
        booth.setBoothId(BOOTH);
        booth.setFestivalId(FESTIVAL);
        booth.setUserId(OWNER);
        booth.setName("와플 부스");
        when(boothRepository.findById(BOOTH)).thenReturn(Optional.of(booth));
    }

    @Test
    void 전체_24칸을_순서대로_신청_상태와_함께_조회() {
        when(seatRepository.findByFestivalId(FESTIVAL)).thenReturn(List.of(seat(BOOTH, "B4")));
        when(boothRepository.findAllById(List.of(BOOTH))).thenReturn(List.of(booth));

        List<BoothSeatResponse> seats = service.getSeats(FESTIVAL);

        assertThat(seats).hasSize(24);
        assertThat(seats.getFirst()).isEqualTo(new BoothSeatResponse("A1", true, null, null));
        assertThat(seats.getLast().seat()).isEqualTo("D6");
        assertThat(seats).filteredOn(s -> !s.available())
                .containsExactly(new BoothSeatResponse("B4", false, BOOTH, "와플 부스"));
    }

    @Test
    void 없는_축제는_조회_불가() {
        assertError(() -> service.getSeats(99L), ErrorCode.FESTIVAL_NOT_FOUND);
    }

    @Test
    void 본인과_관리자는_빈_자리를_등록() {
        assertThat(service.assign(BOOTH, " b4 ", OWNER))
                .isEqualTo(new BoothSeatResponse("B4", false, BOOTH, "와플 부스"));
        assertThat(service.assign(BOOTH, "C1", ADMIN).seat()).isEqualTo("C1");
    }

    @Test
    void 이미_자리가_있으면_기존_자리를_새_자리로_변경() {
        BoothSeat current = seat(BOOTH, "A1");
        when(seatRepository.findByBoothId(BOOTH)).thenReturn(Optional.of(current));

        service.assign(BOOTH, "A2", OWNER);

        assertThat(current.getSeat()).isEqualTo("A2");
        verify(seatRepository).saveAndFlush(current);
    }

    @Test
    void 다른_부스가_쓰는_자리는_409() {
        when(seatRepository.findByFestivalIdAndSeat(FESTIVAL, "A1")).thenReturn(Optional.of(seat(11L, "A1")));

        assertError(() -> service.assign(BOOTH, "A1", OWNER), ErrorCode.BOOTH_SEAT_TAKEN);
        verify(seatRepository, never()).saveAndFlush(any());
    }

    @Test
    void 동시에_신청해_유니크_제약에_걸려도_409() {
        when(seatRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertError(() -> service.assign(BOOTH, "A1", OWNER), ErrorCode.BOOTH_SEAT_TAKEN);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "A0", "A7", "E1", "A", "A11"})
    void 배치도에_없는_자리는_400(String seat) {
        assertError(() -> service.assign(BOOTH, seat, OWNER), ErrorCode.BOOTH_SEAT_INVALID);
    }

    @Test
    void 본인이_취소하면_자리_삭제() {
        service.release(BOOTH, OWNER);
        verify(seatRepository).deleteByBoothId(BOOTH);
    }

    @Test
    void 다른_사용자는_등록과_취소_모두_403() {
        assertError(() -> service.assign(BOOTH, "A1", OTHER), ErrorCode.BOOTH_SEAT_FORBIDDEN);
        assertError(() -> service.release(BOOTH, OTHER), ErrorCode.BOOTH_SEAT_FORBIDDEN);
        verify(seatRepository, never()).saveAndFlush(any());
        verify(seatRepository, never()).deleteByBoothId(any());
    }

    @Test
    void 삭제된_부스는_등록_불가() {
        booth.setIsDeleted(true);
        assertThatThrownBy(() -> service.assign(BOOTH, "A1", OWNER)).hasMessage("부스를 찾을 수 없습니다.");
    }

    private BoothSeat seat(Long boothId, String seat) {
        BoothSeat boothSeat = new BoothSeat();
        boothSeat.setFestivalId(FESTIVAL);
        boothSeat.setBoothId(boothId);
        boothSeat.setSeat(seat);
        return boothSeat;
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }
}
