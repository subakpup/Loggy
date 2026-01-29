package com.c208.loggy.config.util;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class SecurityUtil {

    /**
     * SecurityContext에서 현재 인증된 사용자 ID 추출
     * 인증 정보가 없으면 Optional.empty() 반환
     */
    public Optional<Long> getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof Long) {
            return Optional.of((Long) principal);
        }

        if (principal instanceof String) {
            try {
                return Optional.of(Long.parseLong((String) principal));
            } catch (NumberFormatException e) {
                return Optional.empty();
            }
        }

        return Optional.empty();
    }

    /**
     * 현재 사용자 ID를 반환하거나, 없으면 예외 발생
     */
    public Long getCurrentUserIdOrThrow() {
        return getCurrentUserId().orElseThrow(() -> new RuntimeException("인증 정보가 없습니다."));
    }
}
