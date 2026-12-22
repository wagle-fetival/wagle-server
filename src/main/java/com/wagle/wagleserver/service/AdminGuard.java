package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.exception.UnauthorizedException;
import com.wagle.wagleserver.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

/** 관리자 전용 API 권한 확인. 로그인 안 했으면 401, 관리자(role=ADMIN)가 아니면 403 ADMIN_ONLY */
@Component
public class AdminGuard {

    private final UserRepository userRepository;

    public AdminGuard(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** @return 관리자 userId */
    public Long requireAdmin(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            throw new UnauthorizedException();
        }
        User user = userRepository.findById(userId).orElseThrow(UnauthorizedException::new);
        if (!"ADMIN".equals(user.getRole())) {
            throw new BusinessException(ErrorCode.ADMIN_ONLY);
        }
        return userId;
    }
}
