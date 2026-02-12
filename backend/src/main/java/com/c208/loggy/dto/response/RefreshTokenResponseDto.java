package com.c208.loggy.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RefreshTokenResponseDto {

    private String accessToken;
    private String refreshToken;

    /** AT만 반환 (body 응답용) */
    public static RefreshTokenResponseDto of(String accessToken) {
        return new RefreshTokenResponseDto(accessToken, null);
    }

    /** AT + RT 반환 (내부 사용 — RT는 쿠키로 전달) */
    public static RefreshTokenResponseDto of(String accessToken, String refreshToken) {
        return new RefreshTokenResponseDto(accessToken, refreshToken);
    }
}
