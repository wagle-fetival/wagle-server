package com.wagle.wagleserver.dto;

/** DataGSM 로그인 요청. 콜백 주소로 받은 code와 state를 그대로 전달 */
public record DataGsmLoginRequest(String code, String state) {
}
