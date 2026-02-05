package com.c208.loggy.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 화이트보드 참여자 응답
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WhiteboardParticipantResponse {
    private Long userId;            // 사용자 ID
    private String displayName;     // 표시 이름
    private String cursorPosition;  // 커서 위치 (JSON)
}
