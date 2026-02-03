package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoogleOAuthServiceTest {

    @InjectMocks
    private GoogleOAuthService googleOAuthService;

    @Mock
    private GoogleIdTokenVerifier verifier;

    // Google ID Token 검증 실패면 AUTH_SOCIAL_TOKEN_INVALID
    @Test
    void verifyIdToken_InvalidToken_ThrowsException() throws Exception {
        ReflectionTestUtils.setField(googleOAuthService, "verifier", verifier);
        when(verifier.verify("bad-token")).thenReturn(null);

        assertThatThrownBy(() -> googleOAuthService.verifyIdToken("bad-token"))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_SOCIAL_TOKEN_INVALID);
    }

    // Google 토큰 검증: 정상 토큰이면 사용자 정보 반환
    @Test
    void verifyIdToken_Success_ReturnsUserInfo() throws Exception {
        ReflectionTestUtils.setField(googleOAuthService, "verifier", verifier);
        GoogleIdToken token = mock(GoogleIdToken.class);
        GoogleIdToken.Payload payload = mock(GoogleIdToken.Payload.class);
        when(verifier.verify("good-token")).thenReturn(token);
        when(token.getPayload()).thenReturn(payload);
        when(payload.getEmail()).thenReturn("test@example.com");
        when(payload.getSubject()).thenReturn("sub");

        GoogleOAuthService.GoogleUserInfo info = googleOAuthService.verifyIdToken("good-token");

        assertThat(info.getEmail()).isEqualTo("test@example.com");
        assertThat(info.getProviderUserId()).isEqualTo("sub");
    }
}
