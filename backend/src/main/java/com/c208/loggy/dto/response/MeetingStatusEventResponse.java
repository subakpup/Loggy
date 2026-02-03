package com.c208.loggy.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 회의 상태 변경 WebSocket 이벤트 응답 DTO
 * - /sub/meetings/{meetingId}/status 토픽으로 브로드캐스트
 */
@Getter
@Builder
public class MeetingStatusEventResponse {
    private String eventType;     // STARTED, ENDED
    private Long meetingId;
    private String status;        // CREATED, STARTED, FINISHED
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
}
