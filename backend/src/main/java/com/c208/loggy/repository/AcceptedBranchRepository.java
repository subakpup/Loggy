package com.c208.loggy.repository;

import com.c208.loggy.entity.AcceptedBranch;
import com.c208.loggy.entity.AcceptedBranchId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AcceptedBranchRepository extends JpaRepository<AcceptedBranch, AcceptedBranchId> {

    /** PR에 포함된 브랜치 목록 조회 */
    List<AcceptedBranch> findByPrId(Long prId);
}
