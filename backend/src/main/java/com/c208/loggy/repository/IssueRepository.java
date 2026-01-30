package com.c208.loggy.repository;

import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.type.IssueStatus;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
