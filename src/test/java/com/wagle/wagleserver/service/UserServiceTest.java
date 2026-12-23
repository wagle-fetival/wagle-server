package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.UserUpdateRequest;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private UserRepository userRepository;
    private UserService userService;
    private User user;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        userService = new UserService(userRepository);

        user = new User();
        user.setUserId(1L);
        user.setEmail("a@gsm.hs.kr");
        user.setPassword("hash");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void 이름만_수정하면_비밀번호는_그대로() {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setNickname("새닉네임");

        userService.updateUser(1L, request);

        assertThat(user.getName()).isEqualTo("새닉네임");
        assertThat(user.getPassword()).isEqualTo("hash");
    }

    @ParameterizedTest
    @ValueSource(strings = {"홍", "가나다라마바", "Hong", "홍길1", "홍 길동", "홍길동!", "ㅎㄱㄷ"})
    void 이름이_한글_2에서_5자가_아니면_INVALID_NAME(String name) {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setNickname(name);

        assertError(() -> userService.updateUser(1L, request), ErrorCode.INVALID_NAME);
    }

    @Test
    void 회원정보_수정_이름도_같은_규칙으로_검증() {
        user.setName("기존이름");
        UserUpdateRequest invalid = new UserUpdateRequest();
        invalid.setNickname("nick123");
        assertError(() -> userService.updateUser(1L, invalid), ErrorCode.INVALID_NAME);

        UserUpdateRequest valid = new UserUpdateRequest();
        valid.setNickname(" 김와글 ");
        userService.updateUser(1L, valid);
        assertThat(user.getName()).isEqualTo("김와글");
    }

    @Test
    void 규칙_도입_전_이름을_그대로_보내면_검증하지_않고_다른_항목_수정_가능() {
        user.setName("qa유저");
        UserUpdateRequest request = new UserUpdateRequest();
        request.setNickname("qa유저");
        request.setProfileImage("/uploads/profile/a.png");

        userService.updateUser(1L, request);

        assertThat(user.getName()).isEqualTo("qa유저");
        assertThat(user.getProfileImage()).isEqualTo("/uploads/profile/a.png");
    }

    @Test
    void 비밀번호_확인_없이_탈퇴() {
        userService.deleteUser(1L);

        verify(userRepository).delete(user);
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
        verify(userRepository, never()).save(any());
    }
}
