package com.c208.loggy.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 소셜 로그인 요청 DTO
 * - 클라이언트가 OAuth 인증 후 받은 ID Token과 provider 정보를 전달
 */
@Getter
@NoArgsConstructor
public class SocialLoginRequestDto {

    @NotBlank(message = "ID Token은 필수입니다.")
    private String idToken; // OAuth provider가 발급한 ID Token (서버에서 검증)

    @NotBlank(message = "provider는 필수입니다.")
    private String provider; // OAuth 제공자 ("GOOGLE", "NAVER" 등 → OAuthProvider enum으로 변환)
}
