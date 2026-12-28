package com.wagle.wagleserver.controller;

import com.jayway.jsonpath.JsonPath;
import com.wagle.wagleserver.config.UploadResourceConfig;
import com.wagle.wagleserver.entity.Booth;
import com.wagle.wagleserver.exception.GlobalExceptionHandler;
import com.wagle.wagleserver.repository.BoothRepository;
import com.wagle.wagleserver.repository.BoothSeatRepository;
import com.wagle.wagleserver.repository.CategoryRepository;
import com.wagle.wagleserver.repository.LocationRepository;
import com.wagle.wagleserver.service.AdminGuard;
import com.wagle.wagleserver.service.BoothPosterService;
import com.wagle.wagleserver.service.BoothPosterStorage;
import com.wagle.wagleserver.service.BoothService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigUtils;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.GenericWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.nio.file.Path;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 업로드 → 응답의 posterUrl로 파일 열기 → 삭제까지 실제 저장소로 확인 */
class BoothPosterControllerTest {

    private static final String URL = "/api/booths/10/poster";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};

    @TempDir
    Path uploadDir;
    private MockMvc mockMvc;

    @EnableWebMvc
    static class WebConfig {
    }

    @BeforeEach
    void setUp() {
        Booth booth = new Booth();
        booth.setBoothId(10L);
        booth.setUserId(1L);
        BoothRepository boothRepository = mock(BoothRepository.class);
        when(boothRepository.findById(10L)).thenReturn(Optional.of(booth));
        when(boothRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        AdminGuard adminGuard = mock(AdminGuard.class);
        BoothService boothService = new BoothService(boothRepository, mock(CategoryRepository.class),
                mock(LocationRepository.class), adminGuard, mock(BoothSeatRepository.class));
        BoothPosterService posterService = new BoothPosterService(boothRepository,
                new BoothPosterStorage(uploadDir.toString()), adminGuard);

        GenericWebApplicationContext context = new GenericWebApplicationContext(new MockServletContext());
        AnnotationConfigUtils.registerAnnotationConfigProcessors(context);
        context.registerBean(WebConfig.class);
        context.registerBean(UploadResourceConfig.class, () -> new UploadResourceConfig(uploadDir.toString()));
        context.registerBean(BoothPosterController.class, () -> new BoothPosterController(posterService, boothService));
        context.registerBean(GlobalExceptionHandler.class, () -> new GlobalExceptionHandler());
        context.refresh();
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void 올린_포스터를_posterUrl로_열고_삭제하면_404() throws Exception {
        String body = mockMvc.perform(multipart(URL).file(file(PNG)).session(session(1L)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String posterUrl = JsonPath.read(body, "$.posterUrl");

        mockMvc.perform(get(posterUrl)).andExpect(status().isOk()).andExpect(content().bytes(PNG));

        mockMvc.perform(delete(URL).session(session(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.posterUrl").value((Object) null));
        mockMvc.perform(get(posterUrl)).andExpect(status().isNotFound());
    }

    @Test
    void 비로그인_401_다른_사용자_403_이미지가_아니면_400() throws Exception {
        mockMvc.perform(multipart(URL).file(file(PNG))).andExpect(status().isUnauthorized());
        mockMvc.perform(delete(URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(multipart(URL).file(file(PNG)).session(session(2L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("BOOTH_POSTER_FORBIDDEN"));
        mockMvc.perform(multipart(URL).file(file("<script>".getBytes())).session(session(1L)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BOOTH_POSTER_INVALID_TYPE"));
    }

    private MockMultipartFile file(byte[] content) {
        return new MockMultipartFile("file", "poster.png", "image/png", content);
    }

    private MockHttpSession session(Long userId) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", userId);
        return session;
    }
}
