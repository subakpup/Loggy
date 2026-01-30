package com.c208.loggy.dto.response;

import com.c208.loggy.type.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UserStatusResponseDto {

    private UserStatus status;

    public static UserStatusResponseDto of(UserStatus status) {
        return new UserStatusResponseDto(status);
    }
}
