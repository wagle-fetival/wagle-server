package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.UnauthorizedException;
import com.wagle.wagleserver.repository.UserRepository;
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

class ProfileImageServiceTest {

    private UserRepository userRepository;
    private ProfileImageStorage storage;
    private ProfileImageService service;
    private User user;
    private final MultipartFile file = new MockMultipartFile("file", "a.jpg", "image/jpeg", ProfileImageStorageTest.JPG);

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        storage = mock(ProfileImageStorage.class);
        service = new ProfileImageService(userRepository, storage);
        user = new User();
        user.setUserId(1L);
        user.setProfileImage("/uploads/profile/old.jpg");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void 업로드하면_새_경로로_바꾸고_기존_파일_삭제() {
        when(storage.store(file)).thenReturn("/uploads/profile/new.jpg");

        User result = service.update(1L, file);

        assertThat(result.getProfileImage()).isEqualTo("/uploads/profile/new.jpg");
        verify(storage).delete("/uploads/profile/old.jpg");
    }

    @Test
    void DB_저장이_실패하면_새_파일을_지우고_기존_파일은_유지() {
        when(storage.store(file)).thenReturn("/uploads/profile/new.jpg");
        when(userRepository.save(any())).thenThrow(new IllegalStateException("db"));

        assertThatThrownBy(() -> service.update(1L, file)).isInstanceOf(IllegalStateException.class);

        verify(storage).delete("/uploads/profile/new.jpg");
        verify(storage, never()).delete("/uploads/profile/old.jpg");
    }

    @Test
    void 삭제하면_profileImage_null_파일_삭제() {
        User result = service.delete(1L);

        assertThat(result.getProfileImage()).isNull();
        verify(storage).delete("/uploads/profile/old.jpg");
    }

    @Test
    void 탈퇴한_사용자_세션이면_401() {
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(2L, file)).isInstanceOf(UnauthorizedException.class);
        verify(storage, never()).store(any());
    }
}
