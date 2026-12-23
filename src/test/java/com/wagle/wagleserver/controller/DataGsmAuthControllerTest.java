package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.exception.GlobalExceptionHandler;
import com.wagle.wagleserver.service.DataGsmLoginService;
import com.wagle.wagleserver.service.DataGsmLoginService.LoginStart;
import com.wagle.wagleserver.service.DataGsmLoginService.PendingLogin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DataGsmAuthControllerTest {

    private static final PendingLogin PENDING = new PendingLogin("s", "v", "http://localhost:5173/oauth/callback");
    private static final String BODY = "{\"code\":\"c\",\"state\":\"s\"}";

    private DataGsmLoginService loginService;
    private MockMvc mockMvc;
    private MockHttpSession session;

    @BeforeEach
    void setUp() throws Exception {
        loginService = mock(DataGsmLoginService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new DataGsmAuthController(loginService))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        session = new MockHttpSession();
        when(loginService.start(null)).thenReturn(new LoginStart("https://login", PENDING));
        mockMvc.perform(get("/api/auth/datagsm/login-url").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://login"));
    }

    @Test
    void 로그인에_성공하면_세션_ID를_바꾸고_userId를_저장한다() throws Exception {
        User user = new User();
        user.setUserId(7L);
        user.setPassword("hash");
        when(loginService.login(PENDING, "c", "s")).thenReturn(user);
        String before = session.getId();

        mockMvc.perform(post("/api/auth/datagsm/login").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.password").doesNotExist());

        assertThat(session.getAttribute("userId")).isEqualTo(7L);
        assertThat(session.getId()).isNotEqualTo(before);
    }

    @Test
    void 로그인에_실패하면_로그인되지_않고_state는_다시_쓸_수_없다() throws Exception {
        when(loginService.login(PENDING, "c", "s")).thenThrow(new BusinessException(ErrorCode.OAUTH_CODE_INVALID));
        when(loginService.login(null, "c", "s")).thenThrow(new BusinessException(ErrorCode.OAUTH_STATE_INVALID));

        for (String code : new String[]{"OAUTH_CODE_INVALID", "OAUTH_STATE_INVALID"}) {
            mockMvc.perform(post("/api/auth/datagsm/login").session(session)
                            .contentType(MediaType.APPLICATION_JSON).content(BODY))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(code));
        }
        assertThat(session.getAttribute("userId")).isNull();
    }
}
