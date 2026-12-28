package com.wagle.wagleserver.dto;

import com.wagle.wagleserver.entity.Booth;

/** 배치도의 자리 한 칸. 신청 가능한 자리는 boothId와 boothName이 null */
public record BoothSeatResponse(String seat, boolean available, Long boothId, String boothName) {

    public static BoothSeatResponse empty(String seat) {
        return new BoothSeatResponse(seat, true, null, null);
    }

    public static BoothSeatResponse taken(String seat, Long boothId, Booth booth) {
        return new BoothSeatResponse(seat, false, boothId, booth == null ? null : booth.getName());
    }
}
