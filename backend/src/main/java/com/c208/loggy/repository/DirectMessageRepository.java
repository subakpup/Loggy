package com.c208.loggy.repository;

import com.c208.loggy.entity.dm.DirectMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DirectMessageRepository extends JpaRepository<DirectMessage, Long> {

	// 최신 seq 조회 (새 메시지 seq 채번용)
	Optional<DirectMessage> findTopBySessionIdOrderBySeqDesc(Long sessionId);

	// 2. lastSeq 이후 메시지 조회 (정방향: 실시간 업데이트/미래 메시지)
	List<DirectMessage> findBySessionIdAndSeqGreaterThanOrderBySeqAsc(Long sessionId, Integer lastSeq, Pageable pageable);

	// 3. beforeSeq 이전 메시지 조회 (역방향: 과거 메시지 로딩)
	List<DirectMessage> findBySessionIdAndSeqLessThanOrderBySeqDesc(Long sessionId, Integer beforeSeq, Pageable pageable);

	// 4. 세션의 최신 메시지 조회 (초기 로딩)
	List<DirectMessage> findBySessionIdOrderBySeqDesc(Long sessionId, Pageable pageable);

	// 세션의 안 읽은 메시지 수 (세션 목록에서 사용)
	long countBySessionIdAndIdGreaterThan(Long sessionId, Long lastReadDmId);
}
