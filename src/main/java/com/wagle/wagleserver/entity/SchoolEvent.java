package com.wagle.wagleserver.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 급식실, 행사기획부 등이 축제와 별개로 진행하는 학교 자체 행사 */
@Entity
@Table(name = "school_event")
@Getter
@Setter
public class SchoolEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "school_event_id")
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    // 주최 (예: 급식실, 행사기획부)
    @Column(nullable = false, length = 50)
    private String host;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    // 하루짜리 행사면 startDate와 같다
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(length = 100)
    private String location;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
