package com.c208.loggy.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class TeamMemberResponse {

    private Long userId;
    private String displayName;
    private String email;
    private String role;
    private LocalDateTime joinedAt;
}
