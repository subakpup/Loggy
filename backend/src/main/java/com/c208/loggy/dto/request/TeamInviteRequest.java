package com.c208.loggy.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class TeamInviteRequest {

    @NotNull(message = "초대할 사용자 ID는 필수입니다.")
    private Long targetUserId;
}
