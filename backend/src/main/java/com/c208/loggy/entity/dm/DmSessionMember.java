package com.c208.loggy.entity.dm;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;

/**
 * DM 세션 참여자 엔티티
 * - 세션당 정확히 2명 (복합 PK: session_id + user_id)
 * - 각 유저별 읽음 위치(last_read_dm_id)를 개별 관리
 */
@Entity
@Table(name = "dm_session_members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@IdClass(DmSessionMember.DmSessionMemberId.class)
public class DmSessionMember {

	@Id
	@Column(name = "session_id")
	private Long sessionId;

	@Id
	@Column(name = "user_id")
	private Long userId;

	// 마지막으로 읽은 메시지 ID (이 ID 이후 메시지 = 안 읽음)
	@Column(name = "last_read_dm_id")
	private Long lastReadDmId;

	/** DM창 진입 또는 메시지 확인 시 읽음 위치 업데이트 */
	public void updateLastReadDmId(Long dmId) {
		this.lastReadDmId = dmId;
	}

	/** 복합 PK 클래스 (session_id + user_id) */
	@Getter
	@NoArgsConstructor
	@AllArgsConstructor
	@EqualsAndHashCode
	public static class DmSessionMemberId implements Serializable {
		private Long sessionId;
		private Long userId;
	}
}
