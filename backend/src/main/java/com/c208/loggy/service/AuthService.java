package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.config.security.jwt.JwtTokenProvider;
import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.entity.AuthIdentity;
import com.c208.loggy.entity.User;
import com.c208.loggy.repository.AuthIdentityRepository;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.OAuthProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

/**
 * 인증 서비스
 * - 회원가입, 이메일 중복 확인, 인증 코드 발송/검증 담당
 * - 이메일 인증 완료 후에만 회원가입 가능
 * - 로그인/로그아웃 시 상태 자동 변경(goOnline/goOffline)은 여기서 처리
 * - RT Rotation: 토큰 갱신 시 새 RT도 함께 발급
 * - AT 블랙리스트: 로그아웃 시 AT를 Redis 블랙리스트에 추가
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class AuthService {
    private final UserRepository userRepository;
    private final AuthIdentityRepository authIdentityRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final EmailVerificationService emailVerificationService;
    private final GoogleOAuthService googleOAuthService;
    private final JwtTokenProvider jwtTokenProvider;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final int CODE_EXPIRATION_SECONDS = 300; // 인증 코드 유효 시간 (5분)

    /**
     * 이메일 중복 확인
     */
    public EmailCheckResponseDto checkEmail(String email) {
        boolean exists = userRepository.existsByEmail(email);
        log.debug("이메일 중복 확인: email={}, exists={}", email, exists);
        return EmailCheckResponseDto.of(!exists);
    }

    /**
     * 인증 코드 발송
     */
    public SendCodeResponseDto sendVerificationCode(String email) {
        if (userRepository.existsByEmail(email)) {
            log.warn("이미 가입된 이메일로 인증 시도: {}", email);
            throw new CustomException(ErrorCode.AUTH_EMAIL_DUPLICATED);
        }

        emailVerificationService.checkAndIncrementSendCount(email);
        String code = emailVerificationService.generateAndSaveCode(email);
        emailService.sendVerificationCode(email, code);

        log.info("인증 코드 발송 요청 완료: {}", email);
        return SendCodeResponseDto.of(CODE_EXPIRATION_SECONDS);
    }

    /**
     * 인증 코드 검증
     */
    public VerifyCodeResponseDto verifyCode(String email, String code) {
        boolean hasCode = emailVerificationService.hasStoredCode(email);

        if (!hasCode) {
            log.warn("만료된 인증 코드: email={}", email);
            throw new CustomException(ErrorCode.AUTH_CODE_EXPIRED);
        }

        boolean verified = emailVerificationService.verifyCode(email, code);

        if (!verified) {
            log.warn("잘못된 인증 코드: email={}", email);
            throw new CustomException(ErrorCode.AUTH_INVALID_CODE);
        }

        log.info("인증 코드 검증 성공: {}", email);
        return VerifyCodeResponseDto.of(true);
    }

    /**
     * 회원가입 처리
     */
    @Transactional
    public SignupResponseDto signup(SignupRequestDto request) {
        String email = request.getEmail();

        if (userRepository.existsByEmail(email)) {
            log.warn("회원가입 시 이메일 중복: {}", email);
            throw new CustomException(ErrorCode.AUTH_EMAIL_DUPLICATED);
        }

        if (!emailVerificationService.isVerified(email)) {
            log.warn("이메일 미인증 상태로 회원가입 시도: {}", email);
            throw new CustomException(ErrorCode.AUTH_EMAIL_NOT_VERIFIED);
        }

        String encodedPassword = passwordEncoder.encode(request.getPassword());

        User user = User.builder()
                .email(email)
                .passwordHash(encodedPassword)
                .displayName(request.getDisplayName())
                .build();

        User savedUser = userRepository.save(user);

        emailVerificationService.removeVerified(email);
        emailVerificationService.clearSendCount(email);

        log.info("회원가입 완료: userId={}, email={}", savedUser.getId(), email);
        return SignupResponseDto.from(savedUser);
    }

    /**
     * 이메일/비밀번호 로그인
     */
    @Transactional
    public LoginResponseDto login(LoginRequestDto request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.warn("로그인 실패 - 존재하지 않는 이메일: {}", request.getEmail());
                    return new CustomException(ErrorCode.AUTH_LOGIN_FAILED);
                });

        if (user.getPasswordHash() == null) {
            log.warn("소셜 전용 계정 이메일 로그인 시도: userId={}", user.getId());
            throw new CustomException(ErrorCode.AUTH_SOCIAL_ONLY_ACCOUNT);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            log.warn("로그인 실패 - 비밀번호 불일치: userId={}", user.getId());
            throw new CustomException(ErrorCode.AUTH_LOGIN_FAILED);
        }

        user.goOnline();

        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());

        String redisKey = "refresh:" + user.getId();
        redisTemplate.opsForValue().set(
                redisKey,
                refreshToken,
                jwtTokenProvider.getRefreshTokenExpiration(),
                TimeUnit.MILLISECONDS
        );

        log.info("로그인 성공: userId={}, email={}", user.getId(), user.getEmail());
        return LoginResponseDto.of(accessToken, refreshToken, user);
    }

    /**
     * 소셜 로그인
     */
    @Transactional
    public LoginResponseDto socialLogin(SocialLoginRequestDto request) {
        OAuthProvider provider = OAuthProvider.valueOf(request.getProvider().toUpperCase());

        GoogleOAuthService.GoogleUserInfo googleUser = googleOAuthService.verifyIdToken(request.getIdToken());
        String email = googleUser.getEmail();
        String providerUserId = googleUser.getProviderUserId();

        User user = authIdentityRepository.findByProviderAndProviderUserId(provider, providerUserId)
                .map(AuthIdentity::getUser)
                .orElseGet(() -> {
                    User existingUser = userRepository.findByEmail(email).orElse(null);

                    if (existingUser == null) {
                        String displayName = email.split("@")[0];
                        existingUser = userRepository.save(
                                User.builder()
                                        .email(email)
                                        .passwordHash(null)
                                        .displayName(displayName)
                                        .build()
                        );
                        log.info("소셜 로그인 신규 사용자 생성: userId={}, email={}", existingUser.getId(), email);
                    }

                    authIdentityRepository.save(
                            AuthIdentity.builder()
                                    .user(existingUser)
                                    .provider(provider)
                                    .providerUserId(providerUserId)
                                    .build()
                    );
                    log.info("AuthIdentity 연결: userId={}, provider={}, providerUserId={}", existingUser.getId(), provider, providerUserId);

                    return existingUser;
                });

        user.goOnline();

        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());

        String redisKey = "refresh:" + user.getId();
        redisTemplate.opsForValue().set(
                redisKey,
                refreshToken,
                jwtTokenProvider.getRefreshTokenExpiration(),
                TimeUnit.MILLISECONDS
        );

        log.info("소셜 로그인 성공: userId={}, email={}, provider={}", user.getId(), user.getEmail(), provider);
        return LoginResponseDto.of(accessToken, refreshToken, user);
    }

    /**
     * 로그아웃
     * - Redis에서 RT 삭제
     * - AT를 블랙리스트에 추가 (남은 만료시간 동안)
     * - 사용자 상태를 OFFLINE으로 변경
     */
    @Transactional
    public void logout(Long userId, String accessToken) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        // Redis에서 RefreshToken 삭제
        String redisKey = "refresh:" + userId;
        redisTemplate.delete(redisKey);

        // AccessToken을 블랙리스트에 추가 (로그아웃 후 AT 재사용 방지)
        if (accessToken != null) {
            long remainingTime = jwtTokenProvider.getRemainingExpiration(accessToken);
            if (remainingTime > 0) {
                redisTemplate.opsForValue().set(
                        "blacklist:" + accessToken,
                        "logout",
                        remainingTime,
                        TimeUnit.MILLISECONDS
                );
            }
        }

        user.goOffline();
        log.info("로그아웃 완료: userId={}", userId);
    }

    /**
     * 토큰 갱신 (Refresh Token Rotation)
     * - RT JWT 검증 → Redis 저장값과 비교 → 새 AT + 새 RT 발급
     * - RT 불일치 시 재사용 공격으로 간주하여 해당 사용자 RT 삭제
     */
    public RefreshTokenResponseDto refresh(String refreshToken) {
        // 1. RefreshToken JWT 검증
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            throw new CustomException(ErrorCode.AUTH_TOKEN_INVALID);
        }

        // 2. userId 추출
        Long userId = jwtTokenProvider.getUserIdFromToken(refreshToken);

        // 3. Redis에 저장된 RefreshToken 조회
        String redisKey = "refresh:" + userId;
        Object storedToken = redisTemplate.opsForValue().get(redisKey);

        if (storedToken == null) {
            throw new CustomException(ErrorCode.AUTH_REFRESH_TOKEN_NOT_FOUND);
        }

        // 4. Redis 저장값과 비교 (RT 재사용 공격 감지)
        if (!refreshToken.equals(storedToken.toString())) {
            // 탈취된 RT가 재사용될 수 있으므로 해당 사용자의 RT 삭제 (모든 기기 로그아웃)
            redisTemplate.delete(redisKey);
            log.warn("Refresh Token 재사용 감지 — 모든 세션 무효화: userId={}", userId);
            throw new CustomException(ErrorCode.AUTH_REFRESH_TOKEN_MISMATCH);
        }

        // 5. User 조회
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        // 6. 새 AccessToken + 새 RefreshToken 발급 (Rotation)
        String newAccessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail());
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(user.getId());

        // 7. 새 RT를 Redis에 저장 (기존 RT 덮어쓰기)
        redisTemplate.opsForValue().set(
                redisKey,
                newRefreshToken,
                jwtTokenProvider.getRefreshTokenExpiration(),
                TimeUnit.MILLISECONDS
        );

        log.info("토큰 갱신 완료 (Rotation): userId={}", userId);
        return RefreshTokenResponseDto.of(newAccessToken, newRefreshToken);
    }

    /**
     * 비밀번호 찾기 요청
     */
    @Transactional(readOnly = true)
    public PasswordResetResponseDto requestPasswordReset(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new CustomException(ErrorCode.AUTH_PASSWORD_RESET_USER_NOT_FOUND));

        if (user.getPasswordHash() == null) {
            throw new CustomException(ErrorCode.AUTH_SOCIAL_ONLY_ACCOUNT);
        }

        emailVerificationService.checkAndIncrementSendCount(email);
        String code = emailVerificationService.generateAndSavePasswordResetCode(email);
        emailService.sendPasswordResetCode(email, code);

        log.info("비밀번호 재설정 요청 완료: email={}", email);
        return PasswordResetResponseDto.of(CODE_EXPIRATION_SECONDS);
    }

    /**
     * 비밀번호 재설정
     */
    @Transactional
    public void resetPassword(PasswordResetRequest request) {
        String email = request.getEmail();
        String token = request.getToken();

        if (!emailVerificationService.hasPasswordResetCode(email)) {
            throw new CustomException(ErrorCode.AUTH_CODE_EXPIRED);
        }

        boolean verified = emailVerificationService.verifyPasswordResetCode(email, token);
        if (!verified) {
            throw new CustomException(ErrorCode.AUTH_INVALID_CODE);
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        String encodedPassword = passwordEncoder.encode(request.getNewPassword());
        user.updatePassword(encodedPassword);

        redisTemplate.delete("refresh:" + user.getId());

        log.info("비밀번호 재설정 완료: email={}", email);
    }

    /**
     * 비밀번호 변경
     */
    @Transactional
    public void changePassword(Long userId, PasswordChangeRequestDto request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        if (user.getPasswordHash() == null) {
            throw new CustomException(ErrorCode.AUTH_SOCIAL_ONLY_ACCOUNT);
        }

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new CustomException(ErrorCode.AUTH_PASSWORD_INCORRECT);
        }

        String encodedPassword = passwordEncoder.encode(request.getNewPassword());
        user.updatePassword(encodedPassword);

        redisTemplate.delete("refresh:" + userId);

        log.info("비밀번호 변경 완료: userId={}", userId);
    }

}
