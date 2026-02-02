package com.c208.loggy.dto.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * DM 메시지 전송 요청 DTO
 * - WebSocket /pub/dm.send 에서 사용
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class DmSendRequest {
	// 어떤 대화방에 보내는지
	private Long sessionId;
	// 메시지 내용
	private String content;
}
