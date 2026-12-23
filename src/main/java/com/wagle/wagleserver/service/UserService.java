package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.UserUpdateRequest;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** 이름: 앞뒤 공백 제거 후 한글 2~5자만 허용 */
    private String normalizeName(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (!trimmed.matches("^[가-힣]{2,5}$")) {
            throw new BusinessException(ErrorCode.INVALID_NAME);
        }
        return trimmed;
    }

    public Optional<User> getUser(Long id) {
        return userRepository.findById(id);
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

        return userRepository.save(user);
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 유저입니다."));

        userRepository.delete(user);
    }
}