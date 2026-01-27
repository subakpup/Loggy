package com.c208.loggy.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name="decision_records")
public class DecisionRecord {

    @Id
    @Column(name="id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    //TODO:나중에 issue 만들어지면 그걸로 바꾸기
//    @OneToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "issue_id",nullable = false, unique=true)
//    private Issue issue;

    @Column(name="issue_id",nullable = false)
    private Long issueId;

    //TODO:나중에 pr 만들어지면 그걸로 바꾸기
//    @OneToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "pr_id",nullable = false)
//    private PullRequest pullRequest;

    @Column(name ="pr_id",nullable = false)
    private Long prId;

    @Column(name="issue_title")
    private String issueTitle;

    @Column(name="issue_route")
    private String issueRoute;

    @Column(name="issue_maintainer")
    private String issueMaintainer;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name="accepted_branches",columnDefinition = "text[]")
    private String[] acceptedBranches;

    @Column(name="review_comment")
    private String reviewComment;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name="pr_reason",columnDefinition = "text[]")
    private String[] prReason;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name="todos",columnDefinition = "text[]")
    private String[] todos;

    @Column(name ="ai_commit_summary")
    private String aiCommitSummary;

    @CreationTimestamp
    @Column(name = "created_at",nullable = false,updatable = false)
    private LocalDateTime createdAt;







}
