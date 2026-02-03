package com.c208.loggy.repository;

import com.c208.loggy.entity.Proposal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProposalRepository extends JpaRepository<Proposal, Long> {

    /** 안건에 속한 PR 목록 조회 */
    List<Proposal> findByIssueIdOrderByCreatedAtDesc(Long issueId);
}
