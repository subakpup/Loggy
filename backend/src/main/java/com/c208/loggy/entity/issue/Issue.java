package com.c208.loggy.entity.issue;

import com.c208.loggy.type.IssueStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "issues")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Issue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "meeting_id", nullable = false)
    private Long meetingId;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "maintainer", nullable = false)
    private Long maintainer;

    @Column(name = "parent_issue")
    private Long parentIssue;

    @Column(name = "issue_name", nullable = false, length = 200)
    private String issueName;

    @Column(name = "issue_detail", nullable = false, length = 200)
    private String issueDetail;

    // PostgreSQL ENUM 매핑: JdbcTypeCode + columnDefinition 필수
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "issue_status")
    private IssueStatus status = IssueStatus.OPEN;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @Builder
    public Issue(Long meetingId, Long createdBy, Long maintainer, Long parentIssue,
                 String issueName, String issueDetail) {
        this.meetingId = meetingId;
        this.createdBy = createdBy;
        this.maintainer = maintainer;
        this.parentIssue = parentIssue;
        this.issueName = issueName;
        this.issueDetail = issueDetail;
        this.status = IssueStatus.OPEN;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void update(String name, String detail) {
        this.issueName = name;
        this.issueDetail = detail;
        this.updatedAt = LocalDateTime.now();
    }

    public void toInReview() {
        this.status = IssueStatus.IN_REVIEW;
        this.updatedAt = LocalDateTime.now();
    }

    public void close() {
        this.status = IssueStatus.CLOSED;
        this.closedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void reopen() {
        this.status = IssueStatus.OPEN;
        this.closedAt = null;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isOpen() {
        return this.status == IssueStatus.OPEN;
    }

    public boolean isClosed() {
        return this.status == IssueStatus.CLOSED;
    }
}
