package com.wagle.wagleserver.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
public class Festival {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "festival_id")
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false)
    private String name;

    private Integer year;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(columnDefinition = "TEXT")
    private String description;

    @JsonIgnore

    @Column(nullable = false, length = 4)
    private String password;

    // 채팅방 잠금 (관리자). 상태는 GET /api/festival/{id}/chat-lock 으로 조회
    @JsonIgnore
    @Column(name = "chat_locked")
    private Boolean chatLocked = false;

    @JsonIgnore
    @Column(name = "chat_locked_until")
    private LocalDateTime chatLockedUntil;

    @JsonIgnore
    @Column(name = "chat_lock_reason")
    private String chatLockReason;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Integer getYear() { return year; }
    public void setYear(Integer year) { this.year = year; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Boolean getChatLocked() { return chatLocked; }
    public void setChatLocked(Boolean chatLocked) { this.chatLocked = chatLocked; }

    public LocalDateTime getChatLockedUntil() { return chatLockedUntil; }
    public void setChatLockedUntil(LocalDateTime chatLockedUntil) { this.chatLockedUntil = chatLockedUntil; }

    public String getChatLockReason() { return chatLockReason; }
    public void setChatLockReason(String chatLockReason) { this.chatLockReason = chatLockReason; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}