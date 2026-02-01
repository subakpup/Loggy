package com.c208.loggy.dto.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * DM 세션 생성 요청 DTO
 * - POST /api/v1/dm 에서 사용
 * - 상대방 userId를 받아서 세션 생성 또는 기존 세션 반환
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class DmCreateRequest {
	// DM을 보낼 상대방의 userId
	private Long targetUserId;
}
