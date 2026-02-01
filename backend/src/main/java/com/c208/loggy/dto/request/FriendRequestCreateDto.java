package com.c208.loggy.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 친구 요청 생성 시 요청 본문 DTO */
@Getter
@NoArgsConstructor
public class FriendRequestCreateDto {

    @NotNull(message = "대상 사용자 ID는 필수입니다.")
    private Long targetUserId;
}
