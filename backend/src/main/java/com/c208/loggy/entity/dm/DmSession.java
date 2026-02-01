package com.c208.loggy.entity.dm;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * DM 세션 (1:1 대화방) 엔티티
 * - 두 유저 간 하나의 세션만 존재 (user1_id < user2_id 제약)
 * - 한번 생성되면 영구 유지
 */
@Entity
@Table(name = "dm_sessions")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class DmSession {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 항상 작은 ID가 user1 (DB CHECK 제약조건으로 보장)
	@Column(name = "user1_id", nullable = false)
	private Long user1Id;

	// 항상 큰 ID가 user2
	@Column(name = "user2_id", nullable = false)
	private Long user2Id;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	// 세션 목록 정렬용 (최신 메시지 시간)
	@Column(name = "last_message_at", nullable = false)
	private LocalDateTime lastMessageAt;

	/** 메시지 전송 시 최신 시간으로 갱신 */
	public void updateLastMessageAt(LocalDateTime time) {
		this.lastMessageAt = time;
	}
}
