package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.GlobalExceptionHandler;
import com.wagle.wagleserver.repository.UserRepository;
import com.wagle.wagleserver.service.AdminGuard;
import com.wagle.wagleserver.service.FestivalTeamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FestivalTeamControllerTest {

    private static final String URL = "/api/festival/1/teams";

    private FestivalTeamService festivalTeamService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        festivalTeamService = mock(FestivalTeamService.class);
        UserRepository userRepository = mock(UserRepository.class);
        when(userRepository.findById(5L)).thenReturn(Optional.of(user("USER")));
        when(userRepository.findById(6L)).thenReturn(Optional.of(user("ADMIN")));
        mockMvc = MockMvcBuilders.standaloneSetup(new FestivalTeamController(festivalTeamService, new AdminGuard(userRepository)))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void 조회는_로그인_없이_가능() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isOk());
    }

    @Test
    void 비로그인은_등록_수정_삭제_모두_401() throws Exception {
        for (MockHttpServletRequestBuilder request : writeRequests()) {
            mockMvc.perform(request)
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
        verifyNoInteractions(festivalTeamService);
    }

    @Test
    void 일반_유저는_등록_수정_삭제_모두_403_ADMIN_ONLY() throws Exception {
        for (MockHttpServletRequestBuilder request : writeRequests()) {
            mockMvc.perform(request.session(session(5L)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ADMIN_ONLY"));
        }
        verifyNoInteractions(festivalTeamService);
    }

    @Test
    void 관리자는_등록_201_수정_삭제_200() throws Exception {
        List<MockHttpServletRequestBuilder> requests = writeRequests();
        mockMvc.perform(requests.get(0).session(session(6L))).andExpect(status().isCreated());
        mockMvc.perform(requests.get(1).session(session(6L))).andExpect(status().isOk());
        mockMvc.perform(requests.get(2).session(session(6L))).andExpect(status().isOk());
    }

    private List<MockHttpServletRequestBuilder> writeRequests() {
        return List.of(
                post(URL).contentType(MediaType.APPLICATION_JSON).content("{}"),
                patch(URL + "/3").contentType(MediaType.APPLICATION_JSON).content("{}"),
                delete(URL + "/3"));
    }

    private MockHttpSession session(Long userId) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", userId);
        return session;
    }

    private User user(String role) {
        User user = new User();
        user.setRole(role);
        return user;
    }
}
