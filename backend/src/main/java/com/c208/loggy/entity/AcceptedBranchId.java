package com.c208.loggy.entity;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * accepted_branches 테이블의 복합키 (pr_id + branch_id).
 */
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class AcceptedBranchId implements Serializable {
    private Long prId;
    private Long branchId;
}
