package com.c208.loggy.entity;

import com.c208.loggy.type.ReviewStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * PR 검토(리뷰) 엔티티.
 * 결정권자가 PR을 승인(ACCEPTED) 또는 거절(REJECTED)한 기록.
 */
@Entity
@Table(name = "reviews")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 대상 PR ID */
    @Column(name = "pr_id", nullable = false)
    private Long prId;

    /** 리뷰어(결정권자) ID */
    @Column(name = "reviewer_id", nullable = false)
    private Long reviewerId;

    /** 검토 결과 */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "review_status")
    private ReviewStatus status;

    /** 검토 코멘트 */
    @Column(name = "comment", columnDefinition = "text")
    private String comment;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Builder
    public Review(Long prId, Long reviewerId, ReviewStatus status, String comment) {
        this.prId = prId;
        this.reviewerId = reviewerId;
        this.status = status;
        this.comment = comment;
        this.createdAt = LocalDateTime.now();
    }
}
