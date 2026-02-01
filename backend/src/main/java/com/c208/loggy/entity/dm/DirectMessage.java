package com.c208.loggy.entity.dm;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * DM 메시지 엔티티
 * - 모든 메시지를 DB에 영구 저장 (Redis 사용 안 함)
 * - seq는 세션 내 메시지 순번 (커서 기반 페이징에 사용)
 */
@Entity
@Table(name = "direct_messages")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class DirectMessage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 어떤 대화방의 메시지인지
	@Column(name = "session_id", nullable = false)
	private Long sessionId;

	// 보낸 사람
	@Column(name = "sender_id", nullable = false)
	private Long senderId;

	@Column(nullable = false, columnDefinition = "text")
	private String content;

	// 세션 내 메시지 순번 (세션마다 1부터 시작)
	@Column(nullable = false)
	private Integer seq;

	@Column(name = "send_at", nullable = false)
	private LocalDateTime sendAt;
}
