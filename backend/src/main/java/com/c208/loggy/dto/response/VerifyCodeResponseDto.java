package com.c208.loggy.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 인증 코드 확인 응답 DTO
 * - 인증 성공 여부 반환
 */
// of 메서드에서 주로 사용
// of 메서드에서 return 하는 생성자의 args 와 동일한 생성자가 필요한것임
// 지금은 특수하게 all 로 대처가 가능한 상황이라 all 을 쓴것
@AllArgsConstructor
@Getter
public class VerifyCodeResponseDto {
    private boolean verified;

    // 만들어진 생성자를 반환하는 메서드임. 생성자아님.
    public static VerifyCodeResponseDto of(boolean verified) {
        return new VerifyCodeResponseDto(verified);
    }
}
