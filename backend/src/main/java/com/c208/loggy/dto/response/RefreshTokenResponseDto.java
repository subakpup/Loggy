package com.c208.loggy.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RefreshTokenResponseDto {

    private String accessToken;

    public static RefreshTokenResponseDto of(String accessToken) {
        return new RefreshTokenResponseDto(accessToken);
    }
}
