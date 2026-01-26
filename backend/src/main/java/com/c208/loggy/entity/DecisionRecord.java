package com.c208.loggy.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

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

    @Column(name="issue_id",nullable = false,insertable = false,updatable = false)
    private Long issueId;

    //TODO:나중에 pr 만들어지면 그걸로 바꾸기
//    @OneToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "pr_id",nullable = false)
//    private PullRequest pullRequest;

    @Column(name ="pr_id",nullable = false,insertable = false,updatable = false)
    private Long prId;

    @Column(name ="ai_commit_summary")
    private String aiCommitSummary;

    @CreationTimestamp
    @Column(name = "created_at",nullable = false,updatable = false)
    private LocalDateTime createdAt;







}
