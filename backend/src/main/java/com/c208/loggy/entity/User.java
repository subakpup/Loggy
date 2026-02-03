package com.c208.loggy.entity;

import com.c208.loggy.type.UserStatus;
import jakarta.persistence.*; // JPA 핵심 어노테이션 묶음 : @Entity, @Id, @Column, @Enumerated
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 사용자 엔티티
 * - 회원 정보 저장
 * - 생성/수정 시간 자동 기록 (JPA Auditing)
 */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // 안정성 :
@EntityListeners(AuditingEntityListener.class)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash")
    private String passwordHash;  // BCrypt로 해시된 비밀번호 (로그인 시 passwordEncoder.matches()로 검증, OAuth 전용 유저는 null)

    @Column(name = "display_name", nullable = false, length = 80)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "user_status")
    private UserStatus status = UserStatus.OFFLINE;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Builder
    public User(String email, String passwordHash, String displayName) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.status = UserStatus.OFFLINE;
    }

    public void goOnline() {
        this.status = UserStatus.ONLINE;
    }

    public void goOffline() {
        this.status = UserStatus.OFFLINE;
    }

    public void updatePassword(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
    }

    public void updateStatus(UserStatus newStatus) {
        this.status = newStatus;
    }

    /** 사용자 닉네임(displayName) 변경 — PUT /api/v1/users/me 에서 사용 */
    public void updateDisplayName(String newDisplayName) {
        this.displayName = newDisplayName;
    }
}
