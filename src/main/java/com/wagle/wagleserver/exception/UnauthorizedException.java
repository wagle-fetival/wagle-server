package com.wagle.wagleserver.exception;

/** 로그인이 필요한데 세션이 없을 때 (401) */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException() {
        super("로그인이 필요합니다.");
    }
}
