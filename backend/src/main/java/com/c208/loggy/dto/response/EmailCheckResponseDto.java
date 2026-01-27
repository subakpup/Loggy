package com.c208.loggy.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 이메일 중복 확인 응답 DTO
 * - available: true (사용 가능), false (이미 가입됨)
 */
@AllArgsConstructor
@Getter
public class EmailCheckResponseDto {
    private boolean available = true;

    // of : 의미 가독성
    // EmailCheckResponseDto.of(true);
    // EmailCheckResponseDto(true); true 가 어떤걸 의미하는지 모호함
    public static EmailCheckResponseDto of(boolean available) {
        return new EmailCheckResponseDto(available);
    }
}
