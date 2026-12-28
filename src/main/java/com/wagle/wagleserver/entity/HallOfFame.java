package com.wagle.wagleserver.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 명예의 전당. 축제가 삭제돼도 남아야 하므로 축제 이름을 등록 시점에 함께 저장한다 */
@Entity
@Getter
@Setter
public class HallOfFame {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "hall_of_fame_id")
    private Long id;

    @Column(name = "festival_id", nullable = false)
    private Long festivalId;

    @Column(name = "festival_name", nullable = false)
    private String festivalName;

    @Column(nullable = false)
    private Integer year;

    // rank는 MySQL 8 예약어라 ranking으로 저장하고, API에서는 rank로 주고받는다
    @Column(nullable = false)
    private Integer ranking;

    @Column(name = "award_name", nullable = false, length = 100)
    private String awardName;

    @Column(name = "team_name", nullable = false, length = 100)
    private String teamName;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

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
