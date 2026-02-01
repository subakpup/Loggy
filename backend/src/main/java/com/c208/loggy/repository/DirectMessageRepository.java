package com.c208.loggy.repository;

import com.c208.loggy.entity.dm.DirectMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DirectMessageRepository extends JpaRepository<DirectMessage, Long> {

	// 최신 seq 조회 (새 메시지 seq 채번용)
	Optional<DirectMessage> findTopBySessionIdOrderBySeqDesc(Long sessionId);

	// lastSeq 이후 메시지 조회 (커서 기반 페이징)
	List<DirectMessage> findBySessionIdAndSeqGreaterThanOrderBySeqAsc(Long sessionId, Integer lastSeq);

	// 세션의 안 읽은 메시지 수 (세션 목록에서 사용)
	long countBySessionIdAndIdGreaterThan(Long sessionId, Long lastReadDmId);
}
