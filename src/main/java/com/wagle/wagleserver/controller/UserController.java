package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.LoginRequest;
import com.wagle.wagleserver.dto.SignupRequest;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.ForbiddenException;
import com.wagle.wagleserver.exception.UnauthorizedException;
import com.wagle.wagleserver.service.ProfileImageService;
import com.wagle.wagleserver.service.UserService;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.wagle.wagleserver.dto.UserResponse;
import com.wagle.wagleserver.dto.UserUpdateRequest;
import org.springframework.web.bind.annotation.PatchMapping;
import com.wagle.wagleserver.dto.UserDeleteRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final ProfileImageService profileImageService;

    public UserController(UserService userService, ProfileImageService profileImageService) {
        this.userService = userService;
        this.profileImageService = profileImageService;
    }

    @PostMapping("/signup")
    public ResponseEntity<User> signup(@RequestBody SignupRequest request) {
        User user = userService.signup(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }

    @PostMapping("/login")
    public ResponseEntity<User> login(@RequestBody LoginRequest request, HttpSession session) {
        User user = userService.login(request);
        session.setAttribute("userId", user.getUserId());
        return ResponseEntity.ok(user);
    }

    // 새로고침 시 로그인 상태 확인용: 세션 쿠키(JSESSIONID)로 내 정보 조회
    @GetMapping("/me")
    public ResponseEntity<User> getMe(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        User user = userService.getUser(userId).orElse(null);
        if (user == null) { // 세션은 있는데 탈퇴한 유저
            session.invalidate();
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(user);
    }

    // 내 프로필 사진 변경: multipart/form-data, 파트 이름 file (jpg/png/webp, 5MB 이하)
    @PostMapping(value = "/me/profile-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<User> uploadProfileImage(@RequestParam("file") MultipartFile file, HttpSession session) {
        return ResponseEntity.ok(profileImageService.update(requireLogin(session), file));
    }

    // 내 프로필 사진 삭제 (profileImage → null)
    @DeleteMapping("/me/profile-image")
    public ResponseEntity<User> deleteProfileImage(HttpSession session) {
        return ResponseEntity.ok(profileImageService.delete(requireLogin(session)));
    }

    // 로그인 없이 조회 가능. 이메일은 본인에게만 내려준다
    @GetMapping("/{userId}")
    public ResponseEntity<UserResponse> getUserInfo(@PathVariable Long userId, HttpSession session) {
        User user = userService.getUser(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 사용자입니다."));
        return ResponseEntity.ok(UserResponse.of(user, userId.equals(session.getAttribute("userId"))));
    }

    @PatchMapping("/{userId}")
    public ResponseEntity<User> updateUser(@PathVariable Long userId,
            @RequestBody UserUpdateRequest request, HttpSession session) {
        requireSelf(userId, session);
        User user = userService.updateUser(userId, request);
        return ResponseEntity.ok(user);
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<String> deleteUser(@PathVariable Long userId,
            @RequestBody UserDeleteRequest request, HttpSession session) {
        requireSelf(userId, session);
        userService.deleteUser(userId, request);
        session.invalidate();
        return ResponseEntity.ok("탈퇴가 완료되었습니다.");
    }

    private Long requireLogin(HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        return loginUserId;
    }

    // 로그인 안 했으면 401, 다른 사람 계정이면 403
    private void requireSelf(Long userId, HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("userId");
        if (loginUserId == null) {
            throw new UnauthorizedException();
        }
        if (!loginUserId.equals(userId)) {
            throw new ForbiddenException();
        }
    }

    @PostMapping("/logout")
public ResponseEntity<String> logout(HttpSession session) {
    session.invalidate();
    return ResponseEntity.ok("로그아웃 되었습니다.");
}

}
