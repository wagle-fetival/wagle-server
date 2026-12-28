package com.wagle.wagleserver.service;

import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;

/**
 * 부스·공연의 수정용 비밀번호. 선택 값이며 최대 4자.
 * 비밀번호 없이 등록하면 빈 문자열로 저장하고(컬럼이 NOT NULL), 수정·삭제는 로그인한 본인인지로만 확인한다.
 */
final class EditPassword {

    private static final int MAX_LENGTH = 4;

    private EditPassword() {
    }

    /** 저장할 값으로 변환. 없으면 빈 문자열, 4자를 넘으면 EDIT_PASSWORD_TOO_LONG */
    static String normalize(String password) {
        if (password == null) {
            return "";
        }
        if (password.length() > MAX_LENGTH) {
            throw new BusinessException(ErrorCode.EDIT_PASSWORD_TOO_LONG);
        }
        return password;
    }

    /** 비밀번호 없이 등록된 글이면 항상 true. 본인 확인은 호출하는 쪽에서 먼저 한다 */
    static boolean matches(String saved, String input) {
        return saved == null || saved.isEmpty() || saved.equals(input);
    }
}
