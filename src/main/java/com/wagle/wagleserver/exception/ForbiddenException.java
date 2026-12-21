package com.wagle.wagleserver.exception;

/** 로그인은 했지만 본인 리소스가 아닐 때 (403) */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException() {
        super("본인 계정만 수정/삭제할 수 있습니다.");
    }
}
