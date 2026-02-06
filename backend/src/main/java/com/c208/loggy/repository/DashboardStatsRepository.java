package com.c208.loggy.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DashboardStatsRepository {

    private final EntityManager entityManager;

    public int countOpenIssuesForMeetingMember(Long userId) {
        Query query = entityManager.createNativeQuery("""
                SELECT COUNT(*)
                  FROM issues i
                  JOIN meeting_members mm ON mm.meeting_id = i.meeting_id
                 WHERE mm.user_id = :userId
                   AND i.status = 'OPEN'
                """);
        Number result = (Number) query.setParameter("userId", userId).getSingleResult();
        return result == null ? 0 : result.intValue();
    }

    public int countPendingProposalsForMaintainer(Long userId) {
        Query query = entityManager.createNativeQuery("""
                SELECT COUNT(*)
                  FROM proposals p
                  JOIN issues i ON i.id = p.issue_id
                 WHERE i.maintainer = :userId
                   AND NOT EXISTS (
                       SELECT 1
                         FROM reviews r
                        WHERE r.pr_id = p.id
                   )
                """);
        Number result = (Number) query.setParameter("userId", userId).getSingleResult();
        return result == null ? 0 : result.intValue();
    }
}
