package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
}
