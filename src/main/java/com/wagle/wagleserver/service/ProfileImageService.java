package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.UnauthorizedException;
import com.wagle.wagleserver.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** 로그인한 사용자 본인의 프로필 사진 변경/삭제 */
@Service
public class ProfileImageService {

    private final UserRepository userRepository;
    private final ProfileImageStorage storage;

    public ProfileImageService(UserRepository userRepository, ProfileImageStorage storage) {
        this.userRepository = userRepository;
        this.storage = storage;
    }

    /** 새 사진 저장 후 profileImage 교체. 저장이 끝난 뒤에 기존 사진 파일을 지운다 */
    public User update(Long userId, MultipartFile file) {
        User user = findUser(userId);
        String oldPath = user.getProfileImage();
        String newPath = storage.store(file);

        user.setProfileImage(newPath);
        User saved;
        try {
            saved = userRepository.save(user);
        } catch (RuntimeException e) {
            storage.delete(newPath); // DB 반영 실패 시 방금 올린 파일 정리
            throw e;
        }
        storage.delete(oldPath);
        return saved;
    }

    /** 사진 파일 삭제 후 profileImage를 null로 */
    public User delete(Long userId) {
        User user = findUser(userId);
        String oldPath = user.getProfileImage();
        user.setProfileImage(null);
        User saved = userRepository.save(user);
        storage.delete(oldPath);
        return saved;
    }

    // 세션은 있는데 탈퇴한 사용자면 로그인 필요로 처리
    private User findUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(UnauthorizedException::new);
    }
}
