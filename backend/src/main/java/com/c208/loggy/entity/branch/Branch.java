package com.c208.loggy.entity.branch;

import com.c208.loggy.type.BranchStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "branches")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Branch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "issue_id", nullable = false)
    private Long issueId;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "branch_status")
    private BranchStatus status = BranchStatus.INPROGRESS;

    @Builder
    public Branch(Long issueId, Long createdBy, String name, String description) {
        this.issueId = issueId;
        this.createdBy = createdBy;
        this.name = name;
        this.description = description;
        this.status = BranchStatus.INPROGRESS;
        this.createdAt = LocalDateTime.now();
    }

    public void accept() {
        this.status = BranchStatus.ACCEPTED;
    }

    public void reject() {
        this.status = BranchStatus.REJECTED;
    }

    public boolean isInProgress() {
        return this.status == BranchStatus.INPROGRESS;
    }
}
