package com.wagle.wagleserver.service;

import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import team.themoment.datagsm.sdk.oauth.DataGsmOAuthClient;
import team.themoment.datagsm.sdk.oauth.exception.BadRequestException;
import team.themoment.datagsm.sdk.oauth.exception.DataGsmException;
import team.themoment.datagsm.sdk.oauth.model.AuthorizationUrlBuilder;
import team.themoment.datagsm.sdk.oauth.model.UserInfo;

import java.util.List;

/** DataGSM OAuth 서버 통신. 설정이 없으면 앱은 실행되고 호출 시 OAUTH_NOT_CONFIGURED */
@Component
public class DataGsmOAuthGateway {

    private static final Logger log = LoggerFactory.getLogger(DataGsmOAuthGateway.class);
    private static final List<String> SCOPES = List.of("datagsm:account_read", "datagsm:student_read");

    private final DataGsmOAuthClient client;

    public DataGsmOAuthGateway(@Value("${app.datagsm.client-id:}") String clientId,
                               @Value("${app.datagsm.client-secret:}") String clientSecret) {
        this.client = clientId.isBlank() || clientSecret.isBlank()
                ? null
                : DataGsmOAuthClient.builder(clientId.trim(), clientSecret.trim()).build();
    }

    /** 로그인 주소와, 토큰 교환 때 필요한 PKCE codeVerifier */
    public record Authorization(String url, String codeVerifier) {
    }

    public Authorization createAuthorization(String redirectUri, String state) {
        AuthorizationUrlBuilder builder = requireClient().createAuthorizationUrl(redirectUri)
                .state(state)
                .scopes(SCOPES)
                .enablePkce();
        String url = builder.build();
        return new Authorization(url, builder.getCodeVerifier());
    }

    public UserInfo fetchUserInfo(String code, String redirectUri, String codeVerifier) {
        DataGsmOAuthClient oauthClient = requireClient();
        String accessToken;
        try {
            accessToken = oauthClient.exchangeCodeForToken(code, redirectUri, codeVerifier).getAccessToken();
        } catch (BadRequestException e) {
            logFailure("토큰 교환", e);
            throw new BusinessException(ErrorCode.OAUTH_CODE_INVALID);
        } catch (DataGsmException e) {
            logFailure("토큰 교환", e);
            throw new BusinessException(ErrorCode.OAUTH_SERVER_ERROR);
        }
        try {
            return oauthClient.getUserInfo(accessToken);
        } catch (DataGsmException e) {
            logFailure("사용자 정보 조회", e);
            throw new BusinessException(ErrorCode.OAUTH_SERVER_ERROR);
        }
    }

    @PreDestroy
    public void close() {
        if (client != null) {
            client.close();
        }
    }

    private DataGsmOAuthClient requireClient() {
        if (client == null) {
            throw new BusinessException(ErrorCode.OAUTH_NOT_CONFIGURED);
        }
        return client;
    }

    // 토큰·개인정보가 로그에 남지 않도록 응답 본문은 기록하지 않는다
    private void logFailure(String step, DataGsmException e) {
        log.warn("DataGSM {} 실패: status={}, error={}", step, e.getStatusCode(), e.getErrorCode());
    }
}
