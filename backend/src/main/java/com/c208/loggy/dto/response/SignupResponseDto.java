package com.c208.loggy.dto.response;

import com.c208.loggy.entity.User;
import lombok.Builder;
import lombok.Getter;

/**
 * 회원가입 응답 DTO
 * - 회원가입 성공 시 생성된 사용자 정보 반환
 */
@Builder
@Getter
public class SignupResponseDto {
    private Long userId;
    private String email;
    private String displayName;

    // from(User user) : Entity -> DTO 변환 정적 팩토리 메서드

    /**
     * SignupResponseDto.builder()
     *  .userId(...)
     *  .email(...)
     *  ...
     *  이랬는데 from 쓰면
     *  SignupResponseDto.from(user); 의도 가독성이 높아짐
     */
    public static SignupResponseDto from(User user) {
        return SignupResponseDto.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .displayName(user.getDisplayName())
                .build();
    }
}
