package com.c208.loggy.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class LeaderDelegateRequest {

    @NotNull(message = "새 리더 ID는 필수입니다.")
    private Long newLeaderId;
}
