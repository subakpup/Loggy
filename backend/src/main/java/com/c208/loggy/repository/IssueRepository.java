package com.c208.loggy.repository;

import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.type.IssueStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IssueRepository extends JpaRepository<Issue, Long> {

    // 회의의 최상위 안건만 조회 (parentIssue가 null인 것)
    List<Issue> findByMeetingIdAndParentIssueIsNullOrderByCreatedAtDesc(Long meetingId);

    // 회의의 모든 안건 조회
    List<Issue> findByMeetingIdOrderByCreatedAtDesc(Long meetingId);
    List<Issue> findByMeetingIdOrderByCreatedAtAsc(Long meetingId);

    // 특정 안건의 하위 안건 조회
    List<Issue> findByParentIssueOrderByCreatedAtAsc(Long parentIssueId);

    // 회의별 상태별 안건 수 조회
    int countByMeetingIdAndStatus(Long meetingId, IssueStatus status);

    boolean existsById(Long issueId);

    //이슈 닫기
    @Modifying
    @Query("""
            update Issue i
                   set i.status = 'CLOSED',
                       i.updatedAt = current_timestamp,
                       i.closedAt = current_timestamp
                 where i.id = :issueId
                   and i.status <> 'CLOSED'
            """)
    int closeIssue(@Param("issueId") Long issueId);

    //이슈 열기
    @Modifying
    @Query("""
            update Issue i
                   set i.status = 'OPEN',
                       i.updatedAt = current_timestamp,
                       i.closedAt = current_timestamp
                 where i.id = :issueId
                   and i.status <> 'OPEN'
            """)
    int openIssue(@Param("issueId") Long issueId);
    //이슈 루트 생성 쿼리
    @Query(value = """
      WITH RECURSIVE path AS (
        SELECT i.id, i.parent_issue, i.issue_name, 1 AS depth
        FROM issues i
        WHERE i.id = :issueId
        UNION ALL
        SELECT p.id, p.parent_issue, p.issue_name, path.depth + 1
        FROM issues p
        JOIN path ON path.parent_issue = p.id
      )
      SELECT string_agg(issue_name, ' > ' ORDER BY depth DESC) AS route
      FROM path
      """, nativeQuery = true)
    String findIssueRoute(@Param("issueId") Long issueId);


}
