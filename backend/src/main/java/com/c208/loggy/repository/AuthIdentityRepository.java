package com.c208.loggy.repository;

import com.c208.loggy.entity.AuthIdentity;
import com.c208.loggy.type.OAuthProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AuthIdentityRepository extends JpaRepository<AuthIdentity, Long> {

    /**
     * OAuth provider와 provider 측 사용자 ID로 AuthIdentity 조회
     * - 소셜 로그인 시 기존 연결 여부 확인에 사용
     */
    Optional<AuthIdentity> findByProviderAndProviderUserId(OAuthProvider provider, String providerUserId);
}
