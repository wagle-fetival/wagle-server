package com.wagle.wagleserver.dto;

import java.time.LocalDate;

/** 학교 자체 행사 등록 요청 (관리자). endDate를 생략하면 하루짜리 행사, location과 description은 생략 가능 */
public record SchoolEventRequest(
        String title,
        String host,
        LocalDate startDate,
        LocalDate endDate,
        String location,
        String description
) {
}
