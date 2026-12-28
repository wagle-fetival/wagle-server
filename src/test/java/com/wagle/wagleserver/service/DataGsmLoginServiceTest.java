package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.UserRepository;
import com.wagle.wagleserver.service.DataGsmLoginService.LoginStart;
import com.wagle.wagleserver.service.DataGsmLoginService.PendingLogin;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import team.themoment.datagsm.sdk.oauth.model.Student;
import team.themoment.datagsm.sdk.oauth.model.Teacher;
import team.themoment.datagsm.sdk.oauth.model.UserInfo;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DataGsmLoginServiceTest {

    private static final String PROD = "https://wagle.example/oauth/callback";
    private static final String LOCAL = "http://localhost:5173/oauth/callback";
    private static final String EMAIL = "s00001@gsm.hs.kr";
    private static final PendingLogin PENDING = new PendingLogin("state", "verifier", PROD);

    private DataGsmOAuthGateway gateway;
    private UserRepository userRepository;
    private DataGsmLoginService service;

    @BeforeEach
    void setUp() {
        gateway = mock(DataGsmOAuthGateway.class);
        userRepository = mock(UserRepository.class);
        service = new DataGsmLoginService(gateway, userRepository, List.of(PROD, LOCAL));
        when(gateway.createAuthorization(anyString(), anyString()))
                .thenReturn(new DataGsmOAuthGateway.Authorization("https://login", "verifier"));
        when(userRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void redirectUri를_생략하면_첫번째_주소를_쓰고_state는_매번_다르다() {
        LoginStart first = service.start(null);
        LoginStart second = service.start(null);

        assertThat(first.url()).isEqualTo("https://login");
        assertThat(first.pending().redirectUri()).isEqualTo(PROD);
        assertThat(first.pending().codeVerifier()).isEqualTo("verifier");
        assertThat(first.pending().state()).isNotEqualTo(second.pending().state());
        verify(gateway).createAuthorization(PROD, first.pending().state());
    }

    @Test
    void 등록된_주소만_redirectUri로_쓸_수_있다() {
        assertThat(service.start(LOCAL).pending().redirectUri()).isEqualTo(LOCAL);
        assertError(() -> service.start("https://evil.example/oauth/callback"), ErrorCode.OAUTH_REDIRECT_URI_NOT_ALLOWED);
    }

    @Test
    void state가_없거나_다르면_DataGSM을_호출하지_않는다() {
        assertError(() -> service.login(null, "code", "state"), ErrorCode.OAUTH_STATE_INVALID);
        assertError(() -> service.login(PENDING, "code", "other"), ErrorCode.OAUTH_STATE_INVALID);
        assertError(() -> service.login(PENDING, "code", null), ErrorCode.OAUTH_STATE_INVALID);
        assertError(() -> service.login(PENDING, " ", "state"), ErrorCode.OAUTH_CODE_INVALID);
        verifyNoInteractions(gateway);
    }

    @Test
    void 기존_회원은_이름과_권한을_유지한다() {
        User admin = new User();
        admin.setUserId(1L);
        admin.setEmail(EMAIL);
        admin.setName("기존이름");
        admin.setRole("ADMIN");
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(admin));
        respond(student("새이름"));

        User result = login();

        assertThat(result).isSameAs(admin);
        assertThat(result.getName()).isEqualTo("기존이름");
        assertThat(result.getRole()).isEqualTo("ADMIN");
        verify(userRepository, never()).save(any());
    }

    @Test
    void 처음_로그인한_학생은_USER로_가입된다() {
        respond(student("홍길동"));

        User result = login();

        assertThat(result.getEmail()).isEqualTo(EMAIL);
        assertThat(result.getName()).isEqualTo("홍길동");
        assertThat(result.getRole()).isEqualTo("USER");
        assertThat(result.getPassword()).isNotBlank();
        verify(userRepository).save(result);
    }

    @Test
    void 처음_로그인한_교사는_교사_이름으로_가입된다() {
        UserInfo info = info(EMAIL);
        Teacher teacher = new Teacher();
        teacher.setName("김선생");
        info.setTeacher(teacher);
        respond(info);

        assertThat(login().getName()).isEqualTo("김선생");
    }

    @Test
    void 학생_교사_정보가_없는_신규_계정은_가입할_수_없다() {
        respond(info(EMAIL));
        assertError(this::login, ErrorCode.OAUTH_PROFILE_NOT_FOUND);
        verify(userRepository, never()).save(any());
    }

    @Test
    void 학교_이메일이_아니면_로그인할_수_없다() {
        respond(info("a@example.com"));
        assertError(this::login, ErrorCode.EMAIL_DOMAIN_NOT_ALLOWED);
        respond(info(null));
        assertError(this::login, ErrorCode.EMAIL_DOMAIN_NOT_ALLOWED);
    }

    @Test
    void 처음_로그인한_학생의_학번을_저장하고_교사는_null() {
        respond(student("홍길동", 2101));
        assertThat(login().getStudentNumber()).isEqualTo(2101);

        UserInfo info = info(EMAIL);
        Teacher teacher = new Teacher();
        teacher.setName("김선생");
        info.setTeacher(teacher);
        respond(info);
        assertThat(login().getStudentNumber()).isNull();
    }

    @Test
    void 기존_회원은_로그인할_때_학번만_최신_값으로_갱신한다() {
        User user = new User();
        user.setEmail(EMAIL);
        user.setName("기존이름");
        user.setRole("ADMIN");
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        respond(student("새이름", 2101));
        assertThat(login().getStudentNumber()).isEqualTo(2101);
        login(); // 같은 학번이면 다시 저장하지 않는다
        verify(userRepository, times(1)).save(user);

        respond(student("새이름", 3101));
        assertThat(login().getStudentNumber()).isEqualTo(3101);
        assertThat(user.getName()).isEqualTo("기존이름");
        assertThat(user.getRole()).isEqualTo("ADMIN");

        respond(student("새이름")); // DataGSM이 학번을 주지 않으면 기존 값 유지
        assertThat(login().getStudentNumber()).isEqualTo(3101);
    }

    private User login() {
        return service.login(PENDING, "code", "state");
    }

    private void respond(UserInfo info) {
        when(gateway.fetchUserInfo(eq("code"), eq(PROD), eq("verifier"))).thenReturn(info);
    }

    private UserInfo info(String email) {
        UserInfo info = new UserInfo();
        info.setEmail(email);
        return info;
    }

    private UserInfo student(String name) {
        return student(name, null);
    }

    private UserInfo student(String name, Integer studentNumber) {
        Student student = new Student();
        student.setName(name);
        student.setStudentNumber(studentNumber);
        UserInfo info = info(EMAIL);
        info.setStudent(student);
        return info;
    }

    private void assertError(ThrowingCallable call, ErrorCode expected) {
        assertThatThrownBy(call).isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }
}
