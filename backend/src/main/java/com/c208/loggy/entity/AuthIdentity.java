package com.c208.loggy.entity;

import com.c208.loggy.type.OAuthProvider;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * OAuth 인증 정보 엔티티
 * - User와 외부 OAuth provider 계정 간의 연결 정보를 저장
 * - 하나의 User가 여러 provider (Google, Naver 등)와 연결 가능 (ManyToOne)
 * - provider + providerUserId 조합으로 고유한 OAuth 계정을 식별
 */
@Entity
@Table(name = "auth_identities")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthIdentity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user; // 연결된 내부 사용자

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "oauth_provider")
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private OAuthProvider provider; // OAuth 제공자 (GOOGLE, NAVER 등)

    @Column(name = "provider_user_id", nullable = false, length = 120)
    private String providerUserId; // OAuth 제공자 측 고유 사용자 ID (Google의 경우 sub 클레임)

    @Builder
    public AuthIdentity(User user, OAuthProvider provider, String providerUserId) {
        this.user = user;
        this.provider = provider;
        this.providerUserId = providerUserId;
    }
}
