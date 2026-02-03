package com.c208.loggy.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * PR에 포함된 브랜치를 나타내는 bridge 엔티티.
 * proposals ↔ branches 간 다대다 관계를 복합키로 관리한다.
 */
@Entity
@Table(name = "accepted_branches")
@IdClass(AcceptedBranchId.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AcceptedBranch {

    @Id
    @Column(name = "pr_id")
    private Long prId;

    @Id
    @Column(name = "branch_id")
    private Long branchId;

    public AcceptedBranch(Long prId, Long branchId) {
        this.prId = prId;
        this.branchId = branchId;
    }
}
