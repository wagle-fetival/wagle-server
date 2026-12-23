package com.wagle.wagleserver.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 체육대회 대진표 (종목별 1개 이상) */
@Entity
@Getter
@Setter
public class SportBracket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bracket_id")
    private Long id;

    @Column(name = "festival_id", nullable = false)
    private Long festivalId;

    @Column(nullable = false, length = 50)
    private String sport;

    // 대진표 트리(BracketNode)를 JSON으로 저장. 수정할 때 통째로 바뀌므로 칸마다 행을 나누지 않는다
    @Column(nullable = false, columnDefinition = "TEXT")
    private String root;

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
