package com.c208.loggy.dto.request;

import com.c208.loggy.type.StrokeTool;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 스트로크 추가 요청 (WebSocket)
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WhiteboardStrokeRequest {
    private String strokeId;        // 클라이언트 생성 UUID
    private StrokeTool tool;        // 도구 타입
    private String color;           // 색상 (hex, e.g., "#FF0000")
    private Integer strokeWidth;    // 선 굵기
    private List<PointRequest> points; // 좌표 목록

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PointRequest {
        private Double x;
        private Double y;
    }
}
