package com.c208.loggy.config.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;

/**
 * JWT 토큰 생성/검증 유틸 클래스
 * - AccessToken: API 인증용 (30분)
 * - RefreshToken: AccessToken 재발급용 (7일)
 *
 * application-secret.yml에서 설정값 주입:
 * - jwt.secret: HMAC 서명용 비밀키 (Base64 인코딩)
 * - jwt.access-token-expiration: AccessToken 만료시간 (ms)
 * - jwt.refresh-token-expiration: RefreshToken 만료시간 (ms)
 */
@Component
public class JwtTokenProvider {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token-expiration}")
    private long accessTokenExpiration;  // 1800000ms = 30분

    @Value("${jwt.refresh-token-expiration}")
    private long refreshTokenExpiration;  // 604800000ms = 7일

    private SecretKey secretKey;

    /** 애플리케이션 시작 시 Base64로 인코딩된 secret을 SecretKey 객체로 변환 */
    @PostConstruct
    protected void init() {
        byte[] keyBytes = Base64.getDecoder().decode(secret);
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * AccessToken 생성
     * - Payload: sub(userId), email, iat(발급시간), exp(만료시간)
     * - API 요청 시 Authorization 헤더에 담아서 사용
     */
    public String generateAccessToken(Long userId, String email) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessTokenExpiration);

        return Jwts.builder()
                .subject(String.valueOf(userId))  // sub: 사용자 식별자
                .claim("email", email)             // 커스텀 클레임
                .issuedAt(now)                     // iat: 발급 시간
                .expiration(expiry)                // exp: 만료 시간
                .signWith(secretKey)               // 서명 (HMAC-SHA)
                .compact();
    }

    /**
     * RefreshToken 생성
     * - Payload: sub(userId), iat, exp만 포함 (최소한의 정보)
     * - Redis에 저장되며, AccessToken 만료 시 재발급에 사용
     */
    public String generateRefreshToken(Long userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + refreshTokenExpiration);

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    /** 토큰에서 userId(sub) 추출 — JwtAuthenticationFilter에서 사용 */
    public Long getUserIdFromToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return Long.parseLong(claims.getSubject());
    }

    /**
     * 토큰 유효성 검증
     * - 서명 위변조 검사 + 만료시간 검사
     * - 실패 시 false 반환 (JwtException: 변조, ExpiredJwtException: 만료 등)
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public long getRefreshTokenExpiration() {
        return refreshTokenExpiration;
    }

    /**
     * 토큰의 남은 만료시간 계산 (밀리초)
     * - AT 블랙리스트 TTL 설정에 사용
     * - 이미 만료되었거나 파싱 실패 시 0 반환
     */
    public long getRemainingExpiration(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            long remaining = claims.getExpiration().getTime() - System.currentTimeMillis();
            return Math.max(0, remaining);
        } catch (JwtException | IllegalArgumentException e) {
            return 0;
        }
    }
}
