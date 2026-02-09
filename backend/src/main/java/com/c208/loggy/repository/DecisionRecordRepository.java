package com.c208.loggy.repository;

import com.c208.loggy.entity.DecisionRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;


public interface DecisionRecordRepository extends JpaRepository<DecisionRecord,Long> {
    //issueId로 decisionRecord 하나 가져오기
    Optional<DecisionRecord> findByIssueId(Long issueId);

    //issueId들로 모든 decisionRecord 가져오기 (IN 쿼리)
    List<DecisionRecord> findAllByIssueIdIn(Collection<Long> issueIds);
}
