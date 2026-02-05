package com.c208.loggy.dto.response;

import com.c208.loggy.dto.redis.WhiteboardStrokeDto;
import com.c208.loggy.type.StrokeTool;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 스트로크 응답
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WhiteboardStrokeResponse {
    private String strokeId;        // 스트로크 ID
    private Long userId;            // 작성자 ID
    private StrokeTool tool;        // 도구 타입
    private String color;           // 색상
    private Integer strokeWidth;    // 선 굵기
    private List<PointResponse> points; // 좌표 목록
    private LocalDateTime createdAt; // 생성 시간

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PointResponse {
        private Double x;
        private Double y;
    }

    public static WhiteboardStrokeResponse from(WhiteboardStrokeDto dto) {
        List<PointResponse> points = dto.getPoints() != null
                ? dto.getPoints().stream()
                        .map(p -> PointResponse.builder()
                                .x(p.getX())
                                .y(p.getY())
                                .build())
                        .toList()
                : List.of();

        return WhiteboardStrokeResponse.builder()
                .strokeId(dto.getStrokeId())
                .userId(dto.getUserId())
                .tool(dto.getTool())
                .color(dto.getColor())
                .strokeWidth(dto.getStrokeWidth())
                .points(points)
                .createdAt(dto.getCreatedAt())
                .build();
    }
}
