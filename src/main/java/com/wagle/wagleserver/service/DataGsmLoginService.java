package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import team.themoment.datagsm.sdk.oauth.model.UserInfo;

import java.io.Serializable;
import java.util.List;
import java.util.UUID;

/** DataGSM OAuth 로그인. 같은 이메일의 회원이 있으면 그 계정으로, 없으면 새로 가입시킨다 */
@Service
public class DataGsmLoginService {

    private final DataGsmOAuthGateway gateway;
    private final UserRepository userRepository;
    private final List<String> redirectUris;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public DataGsmLoginService(DataGsmOAuthGateway gateway, UserRepository userRepository,
                               @Value("${app.datagsm.redirect-uris}") List<String> redirectUris) {
        this.gateway = gateway;
        this.userRepository = userRepository;
        this.redirectUris = redirectUris.stream().map(String::trim).toList();
    }

    /** 콜백 때 검증할 값. 로그인을 시작한 브라우저의 세션에 보관 */
    public record PendingLogin(String state, String codeVerifier, String redirectUri) implements Serializable {
    }

    public record LoginStart(String url, PendingLogin pending) {
    }

    /** redirectUri를 생략하면 설정의 첫 번째 주소 사용 */
    public LoginStart start(String redirectUri) {
        String target = redirectUri == null || redirectUri.isBlank() ? redirectUris.getFirst() : redirectUri;
        if (!redirectUris.contains(target)) {
            throw new BusinessException(ErrorCode.OAUTH_REDIRECT_URI_NOT_ALLOWED);
        }
        String state = UUID.randomUUID().toString();
        DataGsmOAuthGateway.Authorization authorization = gateway.createAuthorization(target, state);
        return new LoginStart(authorization.url(), new PendingLogin(state, authorization.codeVerifier(), target));
    }

    public User login(PendingLogin pending, String code, String state) {
        if (pending == null || !pending.state().equals(state)) {
            throw new BusinessException(ErrorCode.OAUTH_STATE_INVALID);
        }
        if (code == null || code.isBlank()) {
            throw new BusinessException(ErrorCode.OAUTH_CODE_INVALID);
        }

        UserInfo info = gateway.fetchUserInfo(code, pending.redirectUri(), pending.codeVerifier());
        String email = info.getEmail();
        if (email == null || !email.endsWith("@gsm.hs.kr")) {
            throw new BusinessException(ErrorCode.EMAIL_DOMAIN_NOT_ALLOWED);
        }
        return userRepository.findByEmail(email)
                .map(user -> updateStudentNumber(user, info))
                .orElseGet(() -> register(email, info));
    }

    // 학년이 바뀌면 학번도 바뀌므로 로그인할 때마다 맞춘다. 이름과 권한은 건드리지 않는다
    private User updateStudentNumber(User user, UserInfo info) {
        Integer studentNumber = studentNumberOf(info);
        if (studentNumber == null || studentNumber.equals(user.getStudentNumber())) {
            return user;
        }
        user.setStudentNumber(studentNumber);
        return userRepository.save(user);
    }

    private Integer studentNumberOf(UserInfo info) {
        return info.getStudent() == null ? null : info.getStudent().getStudentNumber();
    }

    private User register(String email, UserInfo info) {
        User user = new User();
        user.setEmail(email);
        user.setName(nameOf(info));
        user.setStudentNumber(studentNumberOf(info));
        // password 컬럼이 NOT NULL이라 아무도 모르는 임의 값을 저장 (비밀번호 로그인 불가)
        user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setRole("USER");
        return userRepository.save(user);
    }

    private String nameOf(UserInfo info) {
        String name = null;
        if (info.getStudent() != null) {
            name = info.getStudent().getName();
        } else if (info.getTeacher() != null) {
            name = info.getTeacher().getName();
        }
        if (name == null || name.isBlank()) {
            throw new BusinessException(ErrorCode.OAUTH_PROFILE_NOT_FOUND);
        }
        return name.trim();
    }
}
