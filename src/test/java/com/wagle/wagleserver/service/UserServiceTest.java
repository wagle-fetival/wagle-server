package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.LoginRequest;
import com.wagle.wagleserver.dto.SignupRequest;
import com.wagle.wagleserver.dto.UserUpdateRequest;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private static final String CURRENT = "Current1!";

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private UserRepository userRepository;
    private EmailVerificationService emailVerificationService;
    private UserService userService;
    private User user;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        emailVerificationService = mock(EmailVerificationService.class);
        userService = new UserService(userRepository, emailVerificationService);

        user = new User();
        user.setUserId(1L);
        user.setEmail("a@gsm.hs.kr");
        user.setPassword(encoder.encode(CURRENT));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.findByEmail("a@gsm.hs.kr")).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void 이름만_수정하면_비밀번호는_그대로() {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setNickname("새닉네임");

        userService.updateUser(1L, request);

        assertThat(user.getName()).isEqualTo("새닉네임");
        assertThat(encoder.matches(CURRENT, user.getPassword())).isTrue();
    }

    @Test
    void 로그인_에러_문구() {
        when(userRepository.findByEmail("none@gsm.hs.kr")).thenReturn(Optional.empty());
        LoginRequest noUser = login("none@gsm.hs.kr", CURRENT);
        LoginRequest wrongPw = login("a@gsm.hs.kr", "Wrong123!");

        assertThatThrownBy(() -> userService.login(noUser)).hasMessage("일치하는 회원 정보가 없습니다.");
        assertThatThrownBy(() -> userService.login(wrongPw)).hasMessage("비밀번호가 올바르지 않습니다.");
    }

    @Test
    void 회원가입_이름은_앞뒤_공백_제거_후_저장() {
        when(emailVerificationService.isVerified("new@gsm.hs.kr")).thenReturn(true);

        User saved = userService.signup(signup("  홍길동 "));

        assertThat(saved.getName()).isEqualTo("홍길동");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "홍", "가나다라마바", "Hong", "홍길1", "홍 길동", "홍길동!", "ㅎㄱㄷ"})
    void 회원가입_이름이_한글_2에서_5자가_아니면_INVALID_NAME(String name) {
        when(emailVerificationService.isVerified("new@gsm.hs.kr")).thenReturn(true);

        assertError(() -> userService.signup(signup(name)), ErrorCode.INVALID_NAME);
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

    private SignupRequest signup(String name) {
        SignupRequest request = new SignupRequest();
        request.setEmail("new@gsm.hs.kr");
        request.setPassword("Signup12!");
        request.setNickname(name);
        return request;
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
        verify(userRepository, never()).save(any());
    }

    private LoginRequest login(String email, String password) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }
}
