package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * Google OAuth 서비스
 * - Google API Client 라이브러리의 GoogleIdTokenVerifier를 사용하여
 *   클라이언트가 전달한 ID Token을 서버 측에서 검증
 * - 검증 성공 시 email과 sub(Google 고유 사용자 ID)를 추출하여 반환
 */
@Service
@Slf4j
public class GoogleOAuthService {

    @Value("${google.oauth.client-id}")
    private String clientId; // application.yml의 Google OAuth Client ID (토큰의 audience 검증에 사용)

    private GoogleIdTokenVerifier verifier;

    /**
     * Bean 초기화 시 GoogleIdTokenVerifier 구성
     * - audience를 clientId로 설정하여 해당 앱용 토큰만 허용
     */
    @PostConstruct
    protected void init() {
        verifier = new GoogleIdTokenVerifier.Builder(
                new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(Collections.singletonList(clientId))
                .build();
    }

    /**
     * Google ID Token 검증 후 이메일과 providerUserId(sub) 반환
     * - 토큰 서명, 만료시간, audience 등을 검증
     * - 검증 실패 시 AUTH_SOCIAL_TOKEN_INVALID 예외 발생
     */
    public GoogleUserInfo verifyIdToken(String idTokenString) {
        try {
            GoogleIdToken idToken = verifier.verify(idTokenString); // 서명 + 만료 + audience 검증
            if (idToken == null) {
                log.warn("Google ID Token 검증 실패: 유효하지 않은 토큰");
                throw new CustomException(ErrorCode.AUTH_SOCIAL_TOKEN_INVALID);
            }

            GoogleIdToken.Payload payload = idToken.getPayload();
            String email = payload.getEmail();   // Google 계정 이메일
            String sub = payload.getSubject();   // Google 고유 사용자 ID (AuthIdentity.providerUserId로 저장)

            if (email == null || email.isBlank()) {
                log.warn("Google ID Token에 이메일 정보 없음: sub={}", sub);
                throw new CustomException(ErrorCode.AUTH_SOCIAL_EMAIL_NOT_PROVIDED);
            }

            log.info("Google ID Token 검증 성공: email={}, sub={}", email, sub);
            return new GoogleUserInfo(email, sub);

        } catch (CustomException e) {
            throw e; // 비즈니스 예외는 그대로 전파
        } catch (Exception e) {
            log.error("Google ID Token 검증 중 오류 발생", e); // 네트워크 오류 등 예상치 못한 예외 처리
            throw new CustomException(ErrorCode.AUTH_SOCIAL_TOKEN_INVALID);
        }
    }

    /**
     * Google ID Token에서 추출한 사용자 정보를 담는 내부 VO
     */
    @Getter
    public static class GoogleUserInfo {
        private final String email;          // Google 계정 이메일
        private final String providerUserId; // Google sub (고유 식별자)

        public GoogleUserInfo(String email, String providerUserId) {
            this.email = email;
            this.providerUserId = providerUserId;
        }
    }
}
