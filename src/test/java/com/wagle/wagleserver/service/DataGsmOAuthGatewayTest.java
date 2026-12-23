package com.wagle.wagleserver.service;

import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DataGsmOAuthGatewayTest {

    @Test
    void 설정이_비어_있어도_생성되고_사용할_때만_OAUTH_NOT_CONFIGURED() {
        DataGsmOAuthGateway gateway = new DataGsmOAuthGateway("", "");

        assertThatThrownBy(() -> gateway.createAuthorization("http://localhost:5173/oauth/callback", "state"))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.OAUTH_NOT_CONFIGURED));
        gateway.close();
    }

    @Test
    void 로그인_주소에_state와_PKCE가_들어가고_secret은_들어가지_않는다() {
        DataGsmOAuthGateway gateway = new DataGsmOAuthGateway("test-client", "test-secret");

        DataGsmOAuthGateway.Authorization result =
                gateway.createAuthorization("http://localhost:5173/oauth/callback", "test-state");

        assertThat(result.url())
                .startsWith("https://oauth.authorization.datagsm.kr/v1/oauth/authorize?")
                .contains("client_id=test-client", "state=test-state", "code_challenge=", "code_challenge_method=S256",
                        "account_read", "student_read")
                .doesNotContain("test-secret", result.codeVerifier());
        assertThat(result.codeVerifier()).hasSizeBetween(43, 128);
        gateway.close();
    }
}
