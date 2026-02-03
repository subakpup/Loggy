package com.c208.loggy.dto.response;

import lombok.Builder;
import lombok.Getter;

/**
 * 팀 이벤트 WebSocket 응답 DTO
 * - /sub/users/{userId}/teams 토픽으로 브로드캐스트
 */
@Getter
@Builder
public class TeamEventResponse {
    private String eventType;     // MEMBER_JOINED, MEMBER_KICKED, TEAM_DELETED
    private Long teamId;
    private String teamName;
    private Long userId;          // 이벤트 대상 사용자 ID
    private String userName;      // 이벤트 대상 사용자 이름
}
