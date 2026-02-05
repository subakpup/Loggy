package com.c208.loggy.repository;

import com.c208.loggy.entity.AcceptedBranch;
import com.c208.loggy.entity.AcceptedBranchId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AcceptedBranchRepository extends JpaRepository<AcceptedBranch, AcceptedBranchId> {

    /** PR에 포함된 브랜치 목록 조회 */
    List<AcceptedBranch> findByPrId(Long prId);

    /** 브랜치가 포함된 PR 조회 */
    List<AcceptedBranch> findByBranchId(Long branchId);

    /** PR에 포함된 브랜치 삭제하기 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        delete from AcceptedBranch ab
        where ab.prId = :prId
    """)
    int deleteByPrId(@Param("prId") Long prId);
}
