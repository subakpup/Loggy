package com.c208.loggy.dto.redis;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * 화이트보드 메타정보 (Redis 저장용)
 */
@Getter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class WhiteboardMetaDto {
    private Long scopeId;
    private Long createdBy;
    private LocalDateTime createdAt;
}
