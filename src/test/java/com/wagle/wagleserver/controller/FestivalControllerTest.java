package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.entity.Festival;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.GlobalExceptionHandler;
import com.wagle.wagleserver.repository.UserRepository;
import com.wagle.wagleserver.service.AdminGuard;
import com.wagle.wagleserver.service.FestivalService;
import com.wagle.wagleserver.service.TimelineService;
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

class FestivalControllerTest {

    private FestivalService festivalService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        festivalService = mock(FestivalService.class);
        UserRepository userRepository = mock(UserRepository.class);
        when(userRepository.findById(5L)).thenReturn(Optional.of(user("USER")));
        when(userRepository.findById(6L)).thenReturn(Optional.of(user("ADMIN")));
        mockMvc = MockMvcBuilders.standaloneSetup(new FestivalController(
                        festivalService, mock(TimelineService.class), new AdminGuard(userRepository)))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void 조회는_로그인_없이_가능() throws Exception {
        mockMvc.perform(get("/api/festival")).andExpect(status().isOk());
        mockMvc.perform(get("/api/festival/3/timeline")).andExpect(status().isOk());
    }

    @Test
    void 이름과_연도로_축제를_조회() throws Exception {
        Festival festival = new Festival();
        festival.setName("2026 체육대회");
        festival.setYear(2026);
        when(festivalService.getFestivals("체육대회", 2026)).thenReturn(List.of(festival));

        mockMvc.perform(get("/api/festival").param("name", "체육대회").param("year", "2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("2026 체육대회"));
    }

    @Test
    void 맞는_축제가_없으면_200과_빈_배열() throws Exception {
        mockMvc.perform(get("/api/festival").param("name", "없는 축제"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 연도가_숫자가_아니면_400() throws Exception {
        mockMvc.perform(get("/api/festival").param("year", "abc"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(festivalService);
    }

    @Test
    void 비로그인은_등록_수정_삭제_모두_401() throws Exception {
        for (MockHttpServletRequestBuilder request : writeRequests()) {
            mockMvc.perform(request)
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
        verifyNoInteractions(festivalService);
    }

    @Test
    void 일반_학생은_등록_수정_삭제_모두_403_ADMIN_ONLY() throws Exception {
        for (MockHttpServletRequestBuilder request : writeRequests()) {
            mockMvc.perform(request.session(session(5L)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ADMIN_ONLY"));
        }
        verifyNoInteractions(festivalService);
    }

    @Test
    void 관리자는_등록_수정_가능하고_본문_없이_삭제_가능() throws Exception {
        List<MockHttpServletRequestBuilder> requests = writeRequests();
        mockMvc.perform(requests.get(0).session(session(6L))).andExpect(status().isCreated());
        mockMvc.perform(requests.get(1).session(session(6L))).andExpect(status().isOk());
        mockMvc.perform(requests.get(2).session(session(6L))).andExpect(status().isOk());
    }

    private List<MockHttpServletRequestBuilder> writeRequests() {
        return List.of(
                post("/api/festival").contentType(MediaType.APPLICATION_JSON).content("{}"),
                patch("/api/festival/3").contentType(MediaType.APPLICATION_JSON).content("{}"),
                delete("/api/festival/3"));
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
