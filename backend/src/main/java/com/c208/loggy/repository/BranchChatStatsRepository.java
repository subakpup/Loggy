package com.c208.loggy.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

@Repository
public class BranchChatStatsRepository {

    @PersistenceContext
    private EntityManager em;

    // 브랜치별 commitCount 집계 (채팅 테이블에서 1회 집계)
    public List<BranchCommitStats> findCommitStatsByBranchIds(List<Long> branchIds) {
        if (branchIds == null || branchIds.isEmpty()) {
            return List.of();
        }

        List<Object[]> rows = em.createNativeQuery("""
                SELECT scope_id AS branchId,
                       COUNT(*) FILTER (WHERE chat_type IS NOT NULL) AS commitCount
                  FROM chats
                 WHERE scope_type = 'BRANCH'
                   AND scope_id IN (:branchIds)
                 GROUP BY scope_id
                """)
                .setParameter("branchIds", branchIds)
                .getResultList();

        return rows.stream()
                .map(r -> new BranchCommitStats(
                        ((Number) r[0]).longValue(),
                        ((Number) r[1]).longValue()))
                .collect(Collectors.toList());
    }

    // commitCount: DB에 영구 저장된 커밋 채팅 수 (chat_type IS NOT NULL)
    public record BranchCommitStats(Long branchId, Long commitCount) {}
}
