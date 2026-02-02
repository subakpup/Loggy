package com.c208.loggy.dto.response;

import com.c208.loggy.entity.User;
import lombok.Builder;
import lombok.Getter;

/** 친구 목록 응답 DTO (친구의 기본 정보 및 접속 상태 포함) */
@Getter
@Builder
public class FriendListResponse {

    private Long userId;
    private String displayName;
    private String email;
    private String status;

    public static FriendListResponse from(User user) {
        return FriendListResponse.builder()
                .userId(user.getId())
                .displayName(user.getDisplayName())
                .email(user.getEmail())
                .status(user.getStatus().name())
                .build();
    }
}
