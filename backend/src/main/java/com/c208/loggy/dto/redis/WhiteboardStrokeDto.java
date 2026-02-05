package com.c208.loggy.dto.redis;

import com.c208.loggy.type.StrokeTool;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 화이트보드 스트로크 데이터 (Redis List)
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WhiteboardStrokeDto {
    private String strokeId;        // 클라이언트 생성 UUID
    private Long userId;            // 작성자 ID
    private StrokeTool tool;        // 도구 타입
    private String color;           // 색상 (hex)
    private Integer strokeWidth;    // 선 굵기
    private List<PointDto> points;  // 좌표 목록
    private LocalDateTime createdAt; // 생성 시간

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PointDto {
        private Double x;
        private Double y;
    }
}
