package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.exception.UnauthorizedException;
import com.wagle.wagleserver.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminGuardTest {

    private UserRepository userRepository;
    private AdminGuard adminGuard;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        adminGuard = new AdminGuard(userRepository);
    }

    @Test
    void 비로그인은_401() {
        assertThatThrownBy(() -> adminGuard.requireAdmin(new MockHttpSession()))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void 세션은_있는데_탈퇴한_유저는_401() {
        assertThatThrownBy(() -> adminGuard.requireAdmin(session(99L)))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void 일반_유저는_ADMIN_ONLY() {
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(5L, "USER")));

        assertThatThrownBy(() -> adminGuard.requireAdmin(session(5L)))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.ADMIN_ONLY);
    }

    @Test
    void 관리자는_통과() {
        when(userRepository.findById(6L)).thenReturn(Optional.of(user(6L, "ADMIN")));

        assertThat(adminGuard.requireAdmin(session(6L))).isEqualTo(6L);
    }

    @Test
    void isAdmin은_예외_없이_관리자만_true() {
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(5L, "USER")));
        when(userRepository.findById(6L)).thenReturn(Optional.of(user(6L, "ADMIN")));

        assertThat(adminGuard.isAdmin(6L)).isTrue();
        assertThat(adminGuard.isAdmin(5L)).isFalse();
        assertThat(adminGuard.isAdmin(99L)).isFalse();
        assertThat(adminGuard.isAdmin(null)).isFalse();
    }

    private MockHttpSession session(Long userId) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", userId);
        return session;
    }

    private User user(Long id, String role) {
        User user = new User();
        user.setUserId(id);
        user.setRole(role);
        return user;
    }
}
