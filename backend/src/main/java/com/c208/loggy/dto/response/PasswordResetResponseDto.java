package com.c208.loggy.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PasswordResetResponseDto {

    private int expirationSeconds;

    public static PasswordResetResponseDto of(int expirationSeconds) {
        return new PasswordResetResponseDto(expirationSeconds);
    }
}
