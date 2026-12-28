package com.wagle.wagleserver.service;

import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EditPasswordTest {

    @Test
    void 비밀번호가_없으면_빈_문자열_4자까지는_그대로() {
        assertThat(EditPassword.normalize(null)).isEmpty();
        assertThat(EditPassword.normalize("")).isEmpty();
        assertThat(EditPassword.normalize("1234")).isEqualTo("1234");
    }

    @Test
    void 네_자를_넘으면_EDIT_PASSWORD_TOO_LONG() {
        assertThatThrownBy(() -> EditPassword.normalize("12345"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EDIT_PASSWORD_TOO_LONG);
    }

    @Test
    void 저장된_비밀번호가_있을_때만_비교() {
        assertThat(EditPassword.matches("1234", "1234")).isTrue();
        assertThat(EditPassword.matches("1234", "0000")).isFalse();
        assertThat(EditPassword.matches("1234", null)).isFalse();
        assertThat(EditPassword.matches("", null)).isTrue();
    }
}
