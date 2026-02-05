package com.c208.loggy.dto.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 커서 위치 업데이트 요청 (WebSocket)
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class WhiteboardCursorRequest {
    private Double x;   // X 좌표
    private Double y;   // Y 좌표
}
