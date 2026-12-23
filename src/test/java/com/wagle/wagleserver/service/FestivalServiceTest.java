package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.FestivalCreateRequest;
import com.wagle.wagleserver.dto.FestivalUpdateRequest;
import com.wagle.wagleserver.entity.Festival;
import com.wagle.wagleserver.repository.FestivalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FestivalServiceTest {

    private FestivalRepository festivalRepository;
    private FestivalService festivalService;

    @BeforeEach
    void setUp() {
        festivalRepository = mock(FestivalRepository.class);
        festivalService = new FestivalService(festivalRepository);
        when(festivalRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void 비밀번호_없이_등록하면_빈_문자열로_저장() {
        FestivalCreateRequest request = new FestivalCreateRequest();
        request.setName("와글 축제");

        Festival saved = festivalService.createFestival(request, 6L);

        assertThat(saved.getPassword()).isEmpty();
        assertThat(saved.getUserId()).isEqualTo(6L);
    }

    @Test
    void 만든_사람과_비밀번호를_확인하지_않고_수정_삭제() {
        Festival festival = new Festival();
        festival.setUserId(1L);
        festival.setPassword("1234");
        festival.setName("이전 이름");
        when(festivalRepository.findById(3L)).thenReturn(Optional.of(festival));
        FestivalUpdateRequest request = new FestivalUpdateRequest();
        request.setName("새 이름");

        assertThat(festivalService.updateFestival(3L, request).getName()).isEqualTo("새 이름");

        festivalService.deleteFestival(3L);
        verify(festivalRepository).delete(festival);
    }
}
