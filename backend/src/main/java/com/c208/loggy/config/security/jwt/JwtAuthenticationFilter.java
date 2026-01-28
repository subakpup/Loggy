package com.c208.loggy.config.security.jwt;

import com.c208.loggy.config.security.auth.CustomUserDetailsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JWT 인증 필터
 * - 모든 HTTP 요청에 대해 자동 실행됨 (OncePerRequestFilter)
 * - 요청 헤더에서 JWT를 추출하고, 유효하면 SecurityContext에 인증 정보를 세팅
 *
 * 처리 흐름:
 * 1. Authorization 헤더에서 "Bearer {token}" 추출
 * 2. 토큰 유효성 검증 (서명 + 만료시간)
 * 3. 토큰에서 userId 추출
 * 4. userId로 DB에서 사용자 조회 (CustomUserDetailsService)
 * 5. SecurityContext에 인증 정보 세팅 → 이후 컨트롤러에서 인증된 사용자로 처리
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final CustomUserDetailsService customUserDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // 1. 요청 헤더에서 JWT 토큰 추출
        String token = resolveToken(request);

        // 2. 토큰이 존재하고 유효한 경우에만 인증 처리
        if (token != null && jwtTokenProvider.validateToken(token)) {
            // 3. 토큰에서 userId 추출
            Long userId = jwtTokenProvider.getUserIdFromToken(token);
            // 4. userId로 DB에서 사용자 정보 로드
            UserDetails userDetails = customUserDetailsService.loadUserByUsername(String.valueOf(userId));

            // 5. Spring Security 인증 객체 생성 및 SecurityContext에 등록
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        // 토큰이 없거나 유효하지 않아도 다음 필터로 진행 (permitAll URL은 통과됨)
        filterChain.doFilter(request, response);
    }

    /**
     * Authorization 헤더에서 Bearer 토큰 추출
     * - 형식: "Bearer eyJhbGciOi..." → "eyJhbGciOi..." 반환
     * - 헤더가 없거나 형식이 다르면 null 반환
     */
    private String resolveToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
