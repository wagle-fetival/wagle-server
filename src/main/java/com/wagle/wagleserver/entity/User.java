package com.wagle.wagleserver.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false, unique = true)
    private String email;

    @JsonIgnore // 응답 JSON에 비밀번호(해시)가 내려가지 않도록
    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String name;

    // DataGSM 학번. 로그인할 때마다 갱신하고, 교사 등 학번이 없는 계정은 null
    @Column(name = "student_number")
    private Integer studentNumber;

    @Column(name = "profile_image")
    private String profileImage;

    @Column(nullable = false)
    private String role;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    public void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
    
}