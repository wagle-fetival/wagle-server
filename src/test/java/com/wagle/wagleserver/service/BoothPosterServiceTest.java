package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.Booth;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.BoothRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BoothPosterServiceTest {

    private static final Long OWNER = 1L;
    private static final Long OTHER = 2L;
    private static final Long ADMIN = 100L;
    private static final String OLD = "/uploads/booth-poster/old.png";
    private static final String NEW = "/uploads/booth-poster/new.png";

    private BoothRepository boothRepository;
    private BoothPosterStorage storage;
    private BoothPosterService service;
    private Booth booth;
    private final MultipartFile file = new MockMultipartFile("file", "a.png", "image/png", ProfileImageStorageTest.PNG);

    @BeforeEach
    void setUp() {
        boothRepository = mock(BoothRepository.class);
        storage = mock(BoothPosterStorage.class);
        AdminGuard adminGuard = mock(AdminGuard.class);
        when(adminGuard.isAdmin(ADMIN)).thenReturn(true);
        service = new BoothPosterService(boothRepository, storage, adminGuard);
        booth = new Booth();
        booth.setBoothId(10L);
        booth.setUserId(OWNER);
        booth.setPosterUrl(OLD);
        when(boothRepository.findById(10L)).thenReturn(Optional.of(booth));
        when(boothRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(storage.store(file)).thenReturn(NEW);
    }

    @Test
    void 본인과_관리자는_포스터를_교체하고_기존_파일_삭제() {
        assertThat(service.update(10L, file, OWNER).getPosterUrl()).isEqualTo(NEW);
        verify(storage).delete(OLD);

        booth.setPosterUrl(null);
        assertThat(service.update(10L, file, ADMIN).getPosterUrl()).isEqualTo(NEW);
    }

    @Test
    void 다른_사용자는_등록과_삭제_모두_403() {
        assertForbidden(() -> service.update(10L, file, OTHER));
        assertForbidden(() -> service.delete(10L, OTHER));

        verify(storage, never()).store(any());
        verify(storage, never()).delete(any());
        verify(boothRepository, never()).save(any());
    }

    @Test
    void DB_저장이_실패하면_새_파일을_지우고_기존_파일은_유지() {
        when(boothRepository.save(any())).thenThrow(new IllegalStateException("db"));

        assertThatThrownBy(() -> service.update(10L, file, OWNER)).isInstanceOf(IllegalStateException.class);

        verify(storage).delete(NEW);
        verify(storage, never()).delete(OLD);
    }

    @Test
    void 삭제하면_posterUrl_null_파일_삭제() {
        assertThat(service.delete(10L, OWNER).getPosterUrl()).isNull();
        verify(storage).delete(OLD);
    }

    @Test
    void 없거나_삭제된_부스는_예외() {
        assertThatThrownBy(() -> service.update(999L, file, ADMIN)).hasMessage("부스를 찾을 수 없습니다.");

        booth.setIsDeleted(true);
        assertThatThrownBy(() -> service.update(10L, file, OWNER)).hasMessage("부스를 찾을 수 없습니다.");
        verify(storage, never()).store(any());
    }

    private void assertForbidden(Runnable action) {
        assertThatThrownBy(action::run)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.BOOTH_POSTER_FORBIDDEN);
    }
}
