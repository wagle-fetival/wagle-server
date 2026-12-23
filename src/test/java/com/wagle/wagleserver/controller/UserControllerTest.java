package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.GlobalExceptionHandler;
import com.wagle.wagleserver.service.ProfileImageService;
import com.wagle.wagleserver.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        UserService userService = mock(UserService.class);
        User user = new User();
        user.setUserId(7L);
        user.setEmail("s00000@gsm.hs.kr");
        user.setPassword("hash");
        user.setName("김와글");
        user.setProfileImage("/uploads/profile/a.png");
        user.setRole("USER");
        when(userService.getUser(7L)).thenReturn(Optional.of(user));
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService, mock(ProfileImageService.class)))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void 비로그인_조회는_이메일만_null이고_나머지는_그대로() throws Exception {
        mockMvc.perform(get("/api/users/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(nullValue()))
                .andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.name").value("김와글"))
                .andExpect(jsonPath("$.profileImage").value("/uploads/profile/a.png"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void 다른_사용자가_조회해도_이메일은_null() throws Exception {
        mockMvc.perform(get("/api/users/7").session(session(8L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(nullValue()));
    }

    @Test
    void 본인_조회와_me는_이메일을_내려준다() throws Exception {
        mockMvc.perform(get("/api/users/7").session(session(7L)))
                .andExpect(jsonPath("$.email").value("s00000@gsm.hs.kr"));
        mockMvc.perform(get("/api/users/me").session(session(7L)))
                .andExpect(jsonPath("$.email").value("s00000@gsm.hs.kr"));
    }

    @Test
    void 없는_사용자는_기존처럼_400() throws Exception {
        mockMvc.perform(get("/api/users/99"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("존재하지 않는 사용자입니다."));
    }

    private MockHttpSession session(Long userId) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", userId);
        return session;
    }
}
