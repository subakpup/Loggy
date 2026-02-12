package com.c208.loggy.dto.response;

import com.c208.loggy.entity.User;
import lombok.Builder;
import lombok.Getter;

/**
 * 로그인 응답 DTO
 * - 로그인 성공 시 JWT 토큰과 사용자 정보를 반환
 */
@Builder
@Getter
public class LoginResponseDto {
    private String accessToken;   // API 인증용 토큰 (30분)
    private String refreshToken;  // AccessToken 재발급용 토큰 (7일)
    private UserInfo user;        // 로그인한 사용자 기본 정보

    /** 클라이언트에 전달할 사용자 요약 정보 */
    @Builder
    @Getter
    public static class UserInfo {
        private Long id;
        private String displayName;
        private String status;  // ONLINE, OFFLINE, MEETING, EMPTY
    }

    /** User 엔티티 + 토큰 → 응답 DTO 변환 */
    public static LoginResponseDto of(String accessToken, String refreshToken, User user) {
        return LoginResponseDto.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .user(UserInfo.builder()
                        .id(user.getId())
                        .displayName(user.getDisplayName())
                        .status(user.getStatus().name())
                        .build())
                .build();
    }

    /** 기존 UserInfo로 응답 DTO 생성 (컨트롤러에서 RT 제거 시 사용) */
    public static LoginResponseDto of(String accessToken, String refreshToken, UserInfo userInfo) {
        return LoginResponseDto.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .user(userInfo)
                .build();
    }
}
