package com.c208.loggy.dto.response;

import com.c208.loggy.entity.User;
import com.c208.loggy.type.UserStatus;
import lombok.Builder;
import lombok.Getter;

/**
 * 사용자 프로필 응답 DTO
 * - GET /api/v1/users/me (프로필 조회) 응답
 * - PUT /api/v1/users/me (프로필 수정) 응답
 * - UserSearchResponse와 달리 status 필드를 포함
 */
@Getter
@Builder
public class UserProfileResponse {
    private Long id;
    private String email;
    private String displayName;
    private UserStatus status;

    /** User 엔티티로부터 응답 DTO 생성 */
    public static UserProfileResponse from(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .displayName(user.getDisplayName())
                .status(user.getStatus())
                .build();
    }
}
