package com.c208.loggy.dto.response;

import com.c208.loggy.type.WhiteboardEventType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 화이트보드 브로드캐스트 응답 (WebSocket)
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WhiteboardBroadcastResponse {
    private WhiteboardEventType eventType;  // 이벤트 타입
    private Long userId;                    // 이벤트 발생 사용자
    private Object data;                    // 이벤트 데이터

    public static WhiteboardBroadcastResponse strokeAdd(Long userId, WhiteboardStrokeResponse stroke) {
        return WhiteboardBroadcastResponse.builder()
                .eventType(WhiteboardEventType.STROKE_ADD)
                .userId(userId)
                .data(stroke)
                .build();
    }

    public static WhiteboardBroadcastResponse strokeDelete(Long userId, String strokeId) {
        return WhiteboardBroadcastResponse.builder()
                .eventType(WhiteboardEventType.STROKE_DELETE)
                .userId(userId)
                .data(strokeId)
                .build();
    }

    public static WhiteboardBroadcastResponse cursorMove(Long userId, Double x, Double y) {
        return WhiteboardBroadcastResponse.builder()
                .eventType(WhiteboardEventType.CURSOR_MOVE)
                .userId(userId)
                .data(new CursorData(x, y))
                .build();
    }

    public static WhiteboardBroadcastResponse clear(Long userId) {
        return WhiteboardBroadcastResponse.builder()
                .eventType(WhiteboardEventType.CLEAR)
                .userId(userId)
                .data(null)
                .build();
    }

    public static WhiteboardBroadcastResponse join(Long userId, String displayName) {
        return WhiteboardBroadcastResponse.builder()
                .eventType(WhiteboardEventType.JOIN)
                .userId(userId)
                .data(displayName)
                .build();
    }

    public static WhiteboardBroadcastResponse leave(Long userId) {
        return WhiteboardBroadcastResponse.builder()
                .eventType(WhiteboardEventType.LEAVE)
                .userId(userId)
                .data(null)
                .build();
    }

    @Getter
    @AllArgsConstructor
    public static class CursorData {
        private Double x;
        private Double y;
    }
}
