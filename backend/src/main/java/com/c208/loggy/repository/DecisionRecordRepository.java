package com.c208.loggy.repository;

import com.c208.loggy.entity.DecisionRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;


public interface DecisionRecordRepository extends JpaRepository<DecisionRecord,Long> {

    Optional<DecisionRecord> findByIssueId(Long issueId);
}
