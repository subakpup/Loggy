package com.c208.loggy.dto.response;

import com.c208.loggy.dto.redis.WhiteboardMetaDto;
import com.c208.loggy.dto.redis.WhiteboardStrokeDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 화이트보드 상태 응답
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WhiteboardResponse {
    private Long branchId;                  // 브랜치 ID
    private Long createdBy;                 // 생성자 ID
    private LocalDateTime createdAt;        // 생성 시간
    private LocalDateTime lastActivityAt;   // 마지막 활동 시간
    private List<WhiteboardStrokeResponse> strokes; // 스트로크 목록
    private Set<Long> participants;         // 참여자 목록
    private long strokeCount;               // 스트로크 수
    private long participantCount;          // 참여자 수

    public static WhiteboardResponse from(
            WhiteboardMetaDto meta,
            List<WhiteboardStrokeDto> strokes,
            Set<Long> participants) {

        List<WhiteboardStrokeResponse> strokeResponses = strokes != null
                ? strokes.stream().map(WhiteboardStrokeResponse::from).toList()
                : List.of();

        Set<Long> participantSet = participants != null ? participants : Set.of();

        return WhiteboardResponse.builder()
                .branchId(meta.getBranchId())
                .createdBy(meta.getCreatedBy())
                .createdAt(meta.getCreatedAt())
                .lastActivityAt(meta.getLastActivityAt())
                .strokes(strokeResponses)
                .participants(participantSet)
                .strokeCount(strokeResponses.size())
                .participantCount(participantSet.size())
                .build();
    }
}
