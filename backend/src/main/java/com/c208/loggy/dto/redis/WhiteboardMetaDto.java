package com.c208.loggy.dto.redis;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 화이트보드 메타정보 (Redis Hash)
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WhiteboardMetaDto {
    private Long branchId;          // 브랜치 ID
    private Long createdBy;         // 생성자 ID
    private LocalDateTime createdAt; // 생성 시간
    private LocalDateTime lastActivityAt; // 마지막 활동 시간
}
