package com.c208.loggy.config.security.auth;

import com.c208.loggy.entity.User;
import com.c208.loggy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Spring Security의 UserDetailsService 구현체
 * - JwtAuthenticationFilter에서 토큰 검증 후 사용자 정보를 로드할 때 호출됨
 * - userId(PK)로 DB에서 User를 조회하여 CustomUserDetails로 반환
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * JWT에서 추출한 userId로 사용자 조회
     * - 메서드명은 loadUserByUsername이지만, 실제로는 userId(PK)를 받아서 조회
     * - Spring Security 인터페이스 규약상 메서드명을 변경할 수 없음
     */
    @Override
    public UserDetails loadUserByUsername(String userId) throws UsernameNotFoundException {
        User user = userRepository.findById(Long.parseLong(userId))
                .orElseThrow(() -> new UsernameNotFoundException("사용자를 찾을 수 없습니다: " + userId));
        return new CustomUserDetails(user);
    }
}
