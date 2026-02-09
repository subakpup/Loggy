package com.c208.loggy.dto.response;

import com.c208.loggy.type.UserStatus;
import lombok.Builder;
import lombok.Getter;

/**
 * 사용자 상태 변경 WebSocket 이벤트 응답 DTO
 * - /sub/users/status 토픽으로 브로드캐스트
 */
@Getter
@Builder
public class UserStatusEventResponse {
    private Long userId;
    private String status;        // ONLINE, OFFLINE, MEETING, EMPTY
    private String displayName;
}
