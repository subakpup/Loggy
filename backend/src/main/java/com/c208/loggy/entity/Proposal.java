package com.c208.loggy.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

/**
 * PR(결정 제안) 엔티티.
 * 특정 안건(Issue)에 대해 브랜치를 채택하자는 제안을 나타낸다.
 */
@Entity
@Table(name = "proposals")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Proposal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 대상 안건 ID */
    @Column(name = "issue_id", nullable = false)
    private Long issueId;

    /** PR 생성자 ID */
    @Column(name = "creator_id", nullable = false)
    private Long creatorId;

    /** PR 제목 (안건 이름으로 자동 설정) */
    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /** PR 본문  */
    @Column(name = "pr_content",columnDefinition = "text")
    private String prContent;

    /** PR 근거 목록 */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "pr_reason", columnDefinition = "text[]")
    private String[] prReason;

    /** TODO 목록 */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "todos", columnDefinition = "text[]")
    private String[] todos;

    @Builder
    public Proposal(Long issueId, Long creatorId, String title,
                    String prContent, List<String> prReason, List<String> todos) {
        this.issueId = issueId;
        this.creatorId = creatorId;
        this.title = title;
        this.prContent = prContent;
        this.prReason = prReason != null ? prReason.toArray(new String[0]) : null;
        this.todos = todos != null ? todos.toArray(new String[0]) : null;
        this.createdAt = LocalDateTime.now();
    }
}
