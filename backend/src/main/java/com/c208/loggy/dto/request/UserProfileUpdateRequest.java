package com.c208.loggy.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 프로필 수정 요청 DTO
 * - PUT /api/v1/users/me 에서 사용
 * - displayName만 수정 가능 (User 엔티티의 display_name 컬럼 최대 80자와 동일)
 */
@Getter
@NoArgsConstructor
public class UserProfileUpdateRequest {
    @NotBlank  // null, 빈 문자열, 공백만 있는 문자열 불가
    @Size(max = 80)  // User 엔티티 display_name 컬럼 길이 제한과 동일
    private String displayName;
}
