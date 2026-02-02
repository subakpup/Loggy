package com.c208.loggy.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * DM 세션 목록 응답 DTO
 * - GET /api/v1/dm 응답용
 * - 카카오톡 채팅 목록처럼 대화방 리스트 표시에 사용
 */
@Getter
@Builder
public class DmSessionResponse {
	// 세션(대화방) ID
	private Long sessionId;
	// 상대방 유저 ID
	private Long otherUserId;
	// 상대방 닉네임
	private String otherUserName;
	// 마지막 메시지 내용 미리보기
	private String lastMessage;
	// 마지막 메시지 시간 (목록 정렬 기준)
	private LocalDateTime lastMessageAt;
	// 안 읽은 메시지 수 (뱃지 표시용)
	private long unreadCount;
}
