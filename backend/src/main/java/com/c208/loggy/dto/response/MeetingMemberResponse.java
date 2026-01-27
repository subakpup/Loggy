package com.c208.loggy.dto.response;

import lombok.*;

@Getter
@Builder
public class MeetingMemberResponse {
    private Long userId;
    private String displayName;
    private String role;
    private String status;
}
