package com.c208.loggy.dto.request;

import com.c208.loggy.type.UserStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class UserStatusChangeRequestDto {

    @NotNull(message = "상태값은 필수입니다.")
    private UserStatus status;
}
