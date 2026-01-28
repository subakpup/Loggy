package com.c208.loggy.config.security.auth;

import com.c208.loggy.entity.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Spring Security의 UserDetails 구현체
 * - Spring Security가 인증/인가 시 사용하는 사용자 정보 객체
 * - User 엔티티를 감싸서 Security가 이해할 수 있는 형태로 변환
 */
@Getter
public class CustomUserDetails implements UserDetails {

    private final User user;

    public CustomUserDetails(User user) {
        this.user = user;
    }

    /** 사용자 권한 목록 반환 (현재는 모든 사용자에게 ROLE_USER 부여) */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }

    /** Security가 비밀번호 검증 시 사용 (DB에 저장된 해시값 반환) */
    @Override
    public String getPassword() {
        return user.getPasswordHash();
    }

    /** Security가 사용자 식별에 사용 (userId를 문자열로 반환) */
    @Override
    public String getUsername() {
        return String.valueOf(user.getId());
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /** 탈퇴한 사용자(deletedAt != null)는 비활성 처리 */
    @Override
    public boolean isEnabled() {
        return user.getDeletedAt() == null;
    }
}
