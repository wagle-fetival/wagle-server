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
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserControllerTest {

    private UserService userService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        User user = new User();
        user.setUserId(7L);
        user.setEmail("s00000@gsm.hs.kr");
        user.setPassword("hash");
        user.setName("김와글");
        user.setStudentNumber(2101);
        user.setProfileImage("/uploads/profile/a.png");
        user.setRole("USER");
        when(userService.getUser(7L)).thenReturn(Optional.of(user));
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService, mock(ProfileImageService.class)))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void 비로그인_조회는_이메일과_학번만_null이고_나머지는_그대로() throws Exception {
        mockMvc.perform(get("/api/users/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(nullValue()))
                .andExpect(jsonPath("$.studentNumber").value(nullValue()))
                .andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.name").value("김와글"))
                .andExpect(jsonPath("$.profileImage").value("/uploads/profile/a.png"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void 다른_사용자가_조회해도_이메일과_학번은_null() throws Exception {
        mockMvc.perform(get("/api/users/7").session(session(8L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentNumber").value(nullValue()))
                .andExpect(jsonPath("$.email").value(nullValue()));
    }

    @Test
    void 본인_조회와_me는_이메일과_학번을_내려준다() throws Exception {
        mockMvc.perform(get("/api/users/7").session(session(7L)))
                .andExpect(jsonPath("$.studentNumber").value(2101))
                .andExpect(jsonPath("$.email").value("s00000@gsm.hs.kr"));
        mockMvc.perform(get("/api/users/me").session(session(7L)))
                .andExpect(jsonPath("$.studentNumber").value(2101))
                .andExpect(jsonPath("$.email").value("s00000@gsm.hs.kr"));
    }

    @Test
    void 없는_사용자는_기존처럼_400() throws Exception {
        mockMvc.perform(get("/api/users/99"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("존재하지 않는 사용자입니다."));
    }

    @Test
    void 본인은_본문_없이_탈퇴하고_로그아웃된다() throws Exception {
        MockHttpSession session = session(7L);

        mockMvc.perform(delete("/api/users/7").session(session)).andExpect(status().isOk());

        verify(userService).deleteUser(7L);
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void 탈퇴는_비로그인_401_다른_사람_계정_403() throws Exception {
        mockMvc.perform(delete("/api/users/7")).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/users/7").session(session(8L))).andExpect(status().isForbidden());

        verify(userService, never()).deleteUser(any());
    }

    private MockHttpSession session(Long userId) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", userId);
        return session;
    }
}
