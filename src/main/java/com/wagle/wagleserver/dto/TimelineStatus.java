package com.wagle.wagleserver.dto;

/** 타임라인 공연 상태 */
public enum TimelineStatus {
    UPCOMING("예정"),
    ONGOING("진행중"),
    ENDED("종료"),
    UNSCHEDULED("시간 미정"); // 시작 시간이 없는 공연

    private final String label;

    TimelineStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
