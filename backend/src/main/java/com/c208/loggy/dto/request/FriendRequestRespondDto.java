package com.c208.loggy.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 친구 요청 응답(수락/거절) 시 요청 본문 DTO */
@Getter
@NoArgsConstructor
public class FriendRequestRespondDto {

    @NotNull(message = "수락 여부는 필수입니다.")
    private Boolean accept;
}
