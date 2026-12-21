package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.LoginRequest;
import com.wagle.wagleserver.dto.SignupRequest;
import com.wagle.wagleserver.entity.User;
import com.wagle.wagleserver.exception.ForbiddenException;
import com.wagle.wagleserver.exception.UnauthorizedException;
import com.wagle.wagleserver.service.UserService;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.wagle.wagleserver.dto.UserUpdateRequest;
import org.springframework.web.bind.annotation.PatchMapping;
import com.wagle.wagleserver.dto.UserDeleteRequest;
import org.springframework.web.bind.annotation.DeleteMapping;


@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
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

    @GetMapping("/{userId}")
    public ResponseEntity<User> getUserInfo(@PathVariable Long userId) {
        User user = userService.getUser(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 사용자입니다."));
        return ResponseEntity.ok(user);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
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

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<String> handleForbidden(ForbiddenException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<String> handleUnauthorized(UnauthorizedException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    }
}
