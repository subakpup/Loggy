package com.c208.loggy.dto.response;

import com.c208.loggy.entity.dm.DirectMessage;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * DM 메시지 응답 DTO
 * - GET /api/v1/dm/{sessionId}/messages 응답용
 * - WebSocket으로 실시간 전달 시에도 사용
 */
@Getter
@Builder
public class DmMessageResponse {
	private Long id;
	private Long sessionId;  // WebSocket에서 메시지 필터링용
	private Long senderId;
	private String content;
	private Integer seq;
	private LocalDateTime sendAt;
	// 상대방이 이 메시지를 읽었는지 여부
	private Boolean isRead;

	/**
	 * DirectMessage 엔티티 → 응답 DTO 변환
	 * @param message DB에서 조회한 메시지
	 * @param lastReadDmId 상대방의 마지막 읽은 메시지 ID (이 ID 이하 = 읽음)
	 */
	public static DmMessageResponse from(DirectMessage message, Long lastReadDmId) {
		return DmMessageResponse.builder()
			.id(message.getId())
			.sessionId(message.getSessionId())
			.senderId(message.getSenderId())
			.content(message.getContent())
			.seq(message.getSeq())
			.sendAt(message.getSendAt())
			.isRead(lastReadDmId != null && message.getId() <= lastReadDmId)
			.build();
	}
}

