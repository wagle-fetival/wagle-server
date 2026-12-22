package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.LoginRequest;
import com.wagle.wagleserver.dto.SignupRequest;
import com.wagle.wagleserver.dto.UserUpdateRequest;
import com.wagle.wagleserver.dto.UserDeleteRequest;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private final EmailVerificationService emailVerificationService;

    public UserService(UserRepository userRepository, EmailVerificationService emailVerificationService) {
        this.userRepository = userRepository;
        this.emailVerificationService = emailVerificationService;
    }

    @Transactional
    public User signup(SignupRequest request) {
        if (!request.getEmail().endsWith("@gsm.hs.kr")) {
            throw new BusinessException(ErrorCode.EMAIL_DOMAIN_NOT_ALLOWED);
        }

        if (!isValidPassword(request.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_PASSWORD_FORMAT);
        }

        String name = normalizeName(request.getNickname());

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException(ErrorCode.EMAIL_DUPLICATED);
        }

        if (!emailVerificationService.isVerified(request.getEmail())) {
            throw new BusinessException(ErrorCode.EMAIL_NOT_VERIFIED);
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setName(name);
        user.setRole("USER");

        return userRepository.save(user);
    }

    /** 이름: 앞뒤 공백 제거 후 한글 2~5자만 허용 */
    private String normalizeName(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (!trimmed.matches("^[가-힣]{2,5}$")) {
            throw new BusinessException(ErrorCode.INVALID_NAME);
        }
        return trimmed;
    }

    private boolean isValidPassword(String password) {
        String pattern = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?]).{8,}$";
        return password != null && password.matches(pattern);
    }

    public Optional<User> getUser(Long id) {
        return userRepository.findById(id);
    }

    public User login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BusinessException(ErrorCode.EMAIL_NOT_FOUND));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.PASSWORD_MISMATCH);
        }

        return user;
    }

    @Transactional
    public User updateUser(Long userId, UserUpdateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 유저입니다."));

        // 기존 이름을 그대로 보낸 경우는 검사하지 않음 (규칙 도입 전 가입자가 다른 항목만 수정할 수 있도록)
        if (request.getNickname() != null && !request.getNickname().isBlank()
                && !request.getNickname().trim().equals(user.getName())) {
            user.setName(normalizeName(request.getNickname()));
        }

        if (request.getProfileImage() != null && !request.getProfileImage().isBlank()) {
            user.setProfileImage(request.getProfileImage());
        }

        if (request.getNewPassword() != null && !request.getNewPassword().isBlank()) {
            if (request.getCurrentPassword() == null || !passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
                throw new BusinessException(ErrorCode.PASSWORD_MISMATCH);
            }
            // 가입 때와 같은 형식 검사
            if (!isValidPassword(request.getNewPassword())) {
                throw new BusinessException(ErrorCode.INVALID_PASSWORD_FORMAT);
            }
            if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
                throw new BusinessException(ErrorCode.SAME_AS_CURRENT_PASSWORD);
            }
            user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        }

        return userRepository.save(user);
    }

    @Transactional
    public void deleteUser(Long id, UserDeleteRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 유저입니다."));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.PASSWORD_MISMATCH);
        }

        userRepository.delete(user);
    }
}