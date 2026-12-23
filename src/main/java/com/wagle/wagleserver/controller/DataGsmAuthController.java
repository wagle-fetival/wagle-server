package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.DataGsmLoginRequest;
import com.wagle.wagleserver.dto.DataGsmLoginUrlResponse;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.service.DataGsmLoginService;
import com.wagle.wagleserver.service.DataGsmLoginService.LoginStart;
import com.wagle.wagleserver.service.DataGsmLoginService.PendingLogin;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/datagsm")
public class DataGsmAuthController {

    private static final String PENDING_LOGIN = "datagsmPendingLogin";

    private final DataGsmLoginService loginService;

    public DataGsmAuthController(DataGsmLoginService loginService) {
        this.loginService = loginService;
    }

    /** DataGSM 로그인 주소 발급. 프론트는 받은 url로 이동 (쿠키 포함 요청 필요) */
    @GetMapping("/login-url")
    public ResponseEntity<DataGsmLoginUrlResponse> getLoginUrl(@RequestParam(required = false) String redirectUri,
                                                               HttpSession session) {
        LoginStart start = loginService.start(redirectUri);
        session.setAttribute(PENDING_LOGIN, start.pending());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new DataGsmLoginUrlResponse(start.url()));
    }

    /** 콜백으로 받은 code, state로 로그인. 이후 인증은 기존 로그인과 같은 세션 쿠키 사용 */
    @PostMapping("/login")
    public ResponseEntity<User> login(@RequestBody DataGsmLoginRequest request, HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession();
        PendingLogin pending = (PendingLogin) session.getAttribute(PENDING_LOGIN);
        session.removeAttribute(PENDING_LOGIN); // state는 한 번만 사용
        User user = loginService.login(pending, request.code(), request.state());
        httpRequest.changeSessionId(); // 세션 고정 공격 방지
        session.setAttribute("userId", user.getUserId());
        return ResponseEntity.ok(user);
    }
}
