package com.c208.loggy.repository;

import com.c208.loggy.entity.dm.DmSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DmSessionRepository extends JpaRepository<DmSession, Long> {

	// 두 유저 간 기존 세션 찾기 (user1Id < user2Id 보장 필요)
	Optional<DmSession> findByUser1IdAndUser2Id(Long user1Id, Long user2Id);

	// 내가 포함된 세션 목록 (최신 메시지순)
	List<DmSession> findByUser1IdOrUser2IdOrderByLastMessageAtDesc(Long user1Id, Long user2Id);
}
