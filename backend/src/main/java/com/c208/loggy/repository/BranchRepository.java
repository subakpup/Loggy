package com.c208.loggy.repository;

import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.type.BranchStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    List<Branch> findByIssueIdOrderByCreatedAtAsc(Long issueId);

    int countByIssueId(Long issueId);

    List<Branch> findByIssueIdAndStatus(Long issueId, BranchStatus status);

    boolean existsByIssueIdAndName(Long issueId, String name);

    List<Branch> findByIssueIdIn(List<Long> issueIds);
    
    @Query("SELECT b.issueId, COUNT(b) FROM Branch b WHERE b.issueId IN :issueIds GROUP BY b.issueId")
    List<Object[]> countByIssueIds(@Param("issueIds") List<Long> issueIds);
}
