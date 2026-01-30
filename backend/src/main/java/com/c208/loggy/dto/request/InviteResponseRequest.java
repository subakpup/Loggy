package com.c208.loggy.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class InviteResponseRequest {

    @NotNull(message = "수락 여부는 필수입니다.")
    private Boolean accept;
}
