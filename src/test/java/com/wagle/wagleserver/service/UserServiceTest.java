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
    void 새_비밀번호가_기존과_같으면_SAME_AS_CURRENT_PASSWORD() {
        assertError(update(CURRENT, CURRENT), ErrorCode.SAME_AS_CURRENT_PASSWORD);
    }

    @Test
    void 새_비밀번호_형식이_틀리면_INVALID_PASSWORD_FORMAT() {
        assertError(update(CURRENT, "short1!"), ErrorCode.INVALID_PASSWORD_FORMAT);       // 8자 미만
        assertError(update(CURRENT, "nospecial123"), ErrorCode.INVALID_PASSWORD_FORMAT);  // 특수문자 없음
        assertError(update(CURRENT, "NoDigits!!"), ErrorCode.INVALID_PASSWORD_FORMAT);    // 숫자 없음
    }

    @Test
    void 현재_비밀번호가_틀리면_PASSWORD_MISMATCH_가_먼저() {
        assertError(update("Wrong123!", CURRENT), ErrorCode.PASSWORD_MISMATCH);
        assertError(update(null, "NewPass1!"), ErrorCode.PASSWORD_MISMATCH);
    }

    @Test
    void 올바른_새_비밀번호면_변경() {
        userService.updateUser(1L, request(CURRENT, "NewPass1!"));

        assertThat(encoder.matches("NewPass1!", user.getPassword())).isTrue();
    }

    @Test
    void 새_비밀번호_없이_닉네임만_수정하면_검증하지_않음() {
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
        UserUpdateRequest request = request(CURRENT, "NewPass1!");
        request.setNickname("qa유저");

        userService.updateUser(1L, request);

        assertThat(user.getName()).isEqualTo("qa유저");
        assertThat(encoder.matches("NewPass1!", user.getPassword())).isTrue();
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

    private Runnable update(String current, String next) {
        return () -> userService.updateUser(1L, request(current, next));
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
        verify(userRepository, never()).save(any());
    }

    private UserUpdateRequest request(String current, String next) {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setCurrentPassword(current);
        request.setNewPassword(next);
        return request;
    }

    private LoginRequest login(String email, String password) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }
}
