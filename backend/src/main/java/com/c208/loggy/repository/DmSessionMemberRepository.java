package com.c208.loggy.repository;

import com.c208.loggy.entity.dm.DmSessionMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DmSessionMemberRepository extends JpaRepository<DmSessionMember, DmSessionMember.DmSessionMemberId> {

	// 특정 세션에서 내 멤버 정보 조회 (last_read_dm_id 확인용)
	Optional<DmSessionMember> findBySessionIdAndUserId(Long sessionId, Long userId);

	// 세션 나가기 (멤버 삭제)
	void deleteBySessionIdAndUserId(Long sessionId, Long userId);

	// 내가 참여 중인 세션 목록 조회
	List<DmSessionMember> findByUserId(Long userId);
}
