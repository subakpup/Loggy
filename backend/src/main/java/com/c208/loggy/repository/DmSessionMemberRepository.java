package com.c208.loggy.repository;

import com.c208.loggy.entity.dm.DmSessionMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DmSessionMemberRepository extends JpaRepository<DmSessionMember, DmSessionMember.DmSessionMemberId> {

	// 특정 세션에서 내 멤버 정보 조회 (last_read_dm_id 확인용)
	Optional<DmSessionMember> findBySessionIdAndUserId(Long sessionId, Long userId);
}
