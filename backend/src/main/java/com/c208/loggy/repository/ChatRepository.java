package com.c208.loggy.repository;

import com.c208.loggy.entity.Chat;
import com.c208.loggy.type.ChatScopeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChatRepository extends JpaRepository<Chat, Long> {

    // scopeType + scopeId로 채팅 조회 (seq 오름차순)
    // IM) 페이징 or 무한 스크롤 구현
    List<Chat> findByScopeTypeAndScopeIdOrderBySeqAsc(ChatScopeType scopeType, Long scopeId);

    // scopeType + scopeId로 최신 seq 조회
    // IM) Optional
    Optional<Chat> findTopByScopeTypeAndScopeIdOrderBySeqDesc(ChatScopeType scopeType, Long scopeId);

    // scopeType + scopeId로 채팅 조회 (seq 오름차순, limit는 Pageable로 처리)
    List<Chat> findByScopeTypeAndScopeIdAndSeqGreaterThanOrderBySeqAsc(
            ChatScopeType scopeType, Long scopeId, Long lastSeq, Pageable pageable);

    // 무한 스크롤 (과거 조회)
    List<Chat> findByScopeTypeAndScopeIdAndSeqLessThanOrderBySeqDesc(
            ChatScopeType scopeType, Long scopeId, Long beforeSeq, Pageable pageable);

    // 최신 메시지 조회 (초기 로딩)
    List<Chat> findByScopeTypeAndScopeIdOrderBySeqDesc(
            ChatScopeType scopeType, Long scopeId, Pageable pageable);

    // ANSWER 검증용: scopeType + scopeId + seq로 특정 채팅 조회
    Optional<Chat> findByScopeTypeAndScopeIdAndSeq(ChatScopeType scopeType, Long scopeId, Long seq);

}
