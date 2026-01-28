package com.c208.loggy.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 인증 코드 발송 응답 DTO
 * - 인증 코드 만료 시간 반환
 */
@AllArgsConstructor
@Getter
public class SendCodeResponseDto {

    private int expiresIn;  // 만료 시간 (초)

    public static SendCodeResponseDto of(int expiresIn) {
        return new SendCodeResponseDto(expiresIn);
    }
}
