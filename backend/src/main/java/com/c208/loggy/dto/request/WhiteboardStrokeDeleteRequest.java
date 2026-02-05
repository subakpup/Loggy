package com.c208.loggy.dto.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 스트로크 삭제 요청 (WebSocket)
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class WhiteboardStrokeDeleteRequest {
    private String strokeId;    // 삭제할 스트로크 ID
}
