package com.c208.loggy.config;

import com.c208.loggy.config.security.jwt.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.http.HttpStatus;


/**
 * Spring Security 설정
 * - JWT 기반 인증을 위한 보안 설정
 * - 세션 미사용 (stateless), CSRF 비활성화
 * - URL별 접근 권한 및 JWT 필터 등록
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
@Slf4j
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    /** 비밀번호 암호화에 BCrypt 사용 (회원가입 시 해시, 로그인 시 비교) */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Spring Security 인증 매니저 (로그인 시 인증 처리 담당) */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * HTTP 보안 필터 체인 설정
     *
     * 요청 처리 흐름:
     * HTTP 요청 → JwtAuthenticationFilter → SecurityContext 확인 → 컨트롤러
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // CSRF 비활성화 (JWT 기반 REST API는 쿠키를 사용하지 않으므로 불필요)
                .csrf(AbstractHttpConfigurer::disable)

                // 세션 사용 안 함 (JWT로 인증하므로 서버에 세션 저장 불필요)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                // URL별 접근 권한 설정
                .authorizeHttpRequests(auth -> auth
                        // 인증 없이 접근 가능한 URL (로그인, 회원가입, 이메일 인증 등)
                        .requestMatchers(HttpMethod.OPTIONS,"/**").permitAll()
                        .requestMatchers(
                                "/api/v1/auth/check-email",
                                "/api/v1/auth/email/send-code", //명시적으로 추가
                                "/api/v1/auth/email/verify-code", //명시적으로 추가
                                "/api/v1/auth/signup",
                                "/api/v1/auth/login",
                                "/api/v1/auth/social/**",
                                "/api/v1/auth/refresh",
                                "/api/v1/auth/password/forgot",
                                "/api/v1/auth/password/reset"
                        ).permitAll()
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**","/swagger-ui.html").permitAll()
                        // 그 외 모든 요청은 JWT 인증 필요
                        .requestMatchers("/ws/**").permitAll()
                        // 나머지는 인증 필요
                        .anyRequest().authenticated()
                )
                // 인증되지 않은 요청에 대해 401 응답 반환 (기본값은 403)
                .exceptionHandling(exception ->
                        exception.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                                .accessDeniedHandler((req, res, ex) -> {
                                    log.warn("DENIED {} {} auth={}", req.getMethod(), req.getRequestURI(),
                                            req.getHeader("Authorization") != null);
                                    res.sendError(HttpStatus.FORBIDDEN.value(), "Access Denied");
                                })
                )
                // JWT 필터를 Spring Security 기본 인증 필터 앞에 배치
                // → 매 요청마다 JWT를 먼저 확인하여 SecurityContext에 인증 정보 세팅
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
