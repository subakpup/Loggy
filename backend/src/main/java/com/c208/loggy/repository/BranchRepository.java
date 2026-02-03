package com.c208.loggy.repository;

import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.type.BranchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    List<Branch> findByIssueIdOrderByCreatedAtAsc(Long issueId);

    int countByIssueId(Long issueId);

    List<Branch> findByIssueIdAndStatus(Long issueId, BranchStatus status);

    boolean existsByIssueIdAndName(Long issueId, String name);

    List<Branch> findByIssueIdIn(List<Long> issueIds);
}
