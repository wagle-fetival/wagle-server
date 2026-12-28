package com.wagle.wagleserver.dto;

/** 부스 자리 등록/변경 요청. 예: { "seat": "B4" } */
public record BoothSeatRequest(String seat) {
}
