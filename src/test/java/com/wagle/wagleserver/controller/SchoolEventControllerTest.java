package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.SchoolEventRequest;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.GlobalExceptionHandler;
import com.wagle.wagleserver.repository.UserRepository;
import com.wagle.wagleserver.service.AdminGuard;
import com.wagle.wagleserver.service.SchoolEventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SchoolEventControllerTest {

    private static final String URL = "/api/school-events";

    private SchoolEventService schoolEventService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        schoolEventService = mock(SchoolEventService.class);
        UserRepository userRepository = mock(UserRepository.class);
        when(userRepository.findById(5L)).thenReturn(Optional.of(user("USER")));
        when(userRepository.findById(6L)).thenReturn(Optional.of(user("ADMIN")));
        mockMvc = MockMvcBuilders
                .standaloneSetup(new SchoolEventController(schoolEventService, new AdminGuard(userRepository)))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void 목록과_상세_조회는_로그인_없이_가능() throws Exception {
        mockMvc.perform(get(URL).param("host", "급식실")).andExpect(status().isOk());
        mockMvc.perform(get(URL + "/3")).andExpect(status().isOk());

        verify(schoolEventService).getSchoolEvents("급식실");
        verify(schoolEventService).getSchoolEvent(3L);
    }

    @Test
    void 비로그인은_등록_삭제_모두_401() throws Exception {
        for (MockHttpServletRequestBuilder request : writeRequests()) {
            mockMvc.perform(request)
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
        verifyNoInteractions(schoolEventService);
    }

    @Test
    void 일반_유저는_등록_삭제_모두_403_ADMIN_ONLY() throws Exception {
        for (MockHttpServletRequestBuilder request : writeRequests()) {
            mockMvc.perform(request.session(session(5L)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ADMIN_ONLY"));
        }
        verifyNoInteractions(schoolEventService);
    }

    @Test
    void 관리자는_등록_201_삭제_200() throws Exception {
        List<MockHttpServletRequestBuilder> requests = writeRequests();
        mockMvc.perform(requests.get(0).session(session(6L))).andExpect(status().isCreated());
        mockMvc.perform(requests.get(1).session(session(6L))).andExpect(status().isOk());

        verify(schoolEventService).createSchoolEvent(
                new SchoolEventRequest("잔반 제로 데이", "급식실", LocalDate.of(2026, 12, 30), null, null, null));
        verify(schoolEventService).deleteSchoolEvent(3L);
    }

    @Test
    void 날짜_형식이_틀리면_400_INVALID_REQUEST_BODY() throws Exception {
        mockMvc.perform(post(URL).session(session(6L)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startDate\":\"12월 30일\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"));
    }

    private List<MockHttpServletRequestBuilder> writeRequests() {
        return List.of(
                post(URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"잔반 제로 데이","host":"급식실","startDate":"2026-12-30"}
                        """),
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
