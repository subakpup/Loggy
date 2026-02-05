package com.c208.loggy.dto.response;

import com.c208.loggy.dto.redis.WhiteboardMetaDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * 화이트보드 상태 응답
 * WebRTC 전환으로 스트로크 정보 제거
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WhiteboardResponse {
    private Long branchId;                  // 브랜치 ID
    private Long createdBy;                 // 생성자 ID
    private LocalDateTime createdAt;        // 생성 시간
    private Set<Long> participants;         // 참여자 목록
    private long participantCount;          // 참여자 수

    public static WhiteboardResponse from(
            WhiteboardMetaDto meta,
            Set<Long> participants) {

        Set<Long> participantSet = participants != null ? participants : Set.of();

        return WhiteboardResponse.builder()
                .branchId(meta.getBranchId())
                .createdBy(meta.getCreatedBy())
                .createdAt(meta.getCreatedAt())
                .participants(participantSet)
                .participantCount(participantSet.size())
                .build();
    }
}
