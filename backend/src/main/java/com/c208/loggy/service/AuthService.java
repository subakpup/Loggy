package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.config.security.jwt.JwtTokenProvider;
import com.c208.loggy.dto.request.LoginRequestDto;
import com.c208.loggy.dto.request.SignupRequestDto;
import com.c208.loggy.dto.response.EmailCheckResponseDto;
import com.c208.loggy.dto.response.LoginResponseDto;
import com.c208.loggy.dto.response.SendCodeResponseDto;
import com.c208.loggy.dto.response.SignupResponseDto;
import com.c208.loggy.dto.response.VerifyCodeResponseDto;
import com.c208.loggy.entity.User;
import com.c208.loggy.repository.UserRepository;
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
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final EmailVerificationService emailVerificationService;
    private final JwtTokenProvider jwtTokenProvider;          // JWT 토큰 생성/검증
    private final RedisTemplate<String, Object> redisTemplate; // RefreshToken Redis 저장용

    private static final int CODE_EXPIRATION_SECONDS = 300; // 인증 코드 유효 시간 (5분)

    /**
     * 이메일 중복 확인
     * - 이미 가입된 이메일이면 available=false 반환
     *
     * @param email 확인할 이메일
     * @return 사용 가능 여부 (available: true/false)
     */
    public EmailCheckResponseDto checkEmail(String email) {
        boolean exists = userRepository.existsByEmail(email);
        log.debug("이메일 중복 확인: email={}, exists={}", email, exists);
        return EmailCheckResponseDto.of(!exists); // 존재하면 available=false
    }

    /**
     * 인증 코드 발송
     * - 이미 가입된 이메일이면 예외 발생
     * - Rate Limiting 적용 (시간당 5회)
     * - 비동기로 이메일 발송
     *
     * @param email 인증 코드를 받을 이메일
     * @return 인증 코드 만료 시간 (초)
     * @throws CustomException 이메일 중복 또는 발송 횟수 초과 시
     */
    public SendCodeResponseDto sendVerificationCode(String email) {
        // 이미 가입된 이메일인지 확인
        if (userRepository.existsByEmail(email)) {
            log.warn("이미 가입된 이메일로 인증 시도: {}", email);
            throw new CustomException(ErrorCode.AUTH_EMAIL_DUPLICATED);
        }

        // Rate Limiting 체크
        emailVerificationService.checkAndIncrementSendCount(email);

        // 인증 코드 생성 및 Redis 저장
        String code = emailVerificationService.generateAndSaveCode(email);

        // 이메일 발송 (비동기)
        emailService.sendVerificationCode(email, code);

        log.info("인증 코드 발송 요청 완료: {}", email);
        return SendCodeResponseDto.of(CODE_EXPIRATION_SECONDS);
    }

    /**
     * 인증 코드 검증
     * - 만료된 코드: AUTH_CODE_EXPIRED 예외
     * - 잘못된 코드: AUTH_INVALID_CODE 예외
     * - 성공 시: 인증 완료 상태 저장 (30분 유효)
     *
     * @param email 인증할 이메일
     * @param code  사용자가 입력한 인증 코드
     * @return 인증 성공 여부
     */
    public VerifyCodeResponseDto verifyCode(String email, String code) {
        // 먼저 저장된 코드가 있는지 확인 (만료/불일치 구분)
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
     * 1. 이메일 중복 확인
     * 2. 이메일 인증 완료 여부 확인
     * 3. 비밀번호 암호화 후 저장
     * 4. 인증 상태 및 발송 횟수 초기화
     *
     * @param request 회원가입 요청 (email, password, displayName)
     * @return 생성된 사용자 정보
     * @throws CustomException 이메일 중복 또는 미인증 시
     */
    @Transactional
    public SignupResponseDto signup(SignupRequestDto request) {
        String email = request.getEmail();

        // 1. 이메일 중복 확인
        if (userRepository.existsByEmail(email)) {
            log.warn("회원가입 시 이메일 중복: {}", email);
            throw new CustomException(ErrorCode.AUTH_EMAIL_DUPLICATED);
        }

        // 2. 이메일 인증 완료 여부 확인
        if (!emailVerificationService.isVerified(email)) {
            log.warn("이메일 미인증 상태로 회원가입 시도: {}", email);
            throw new CustomException(ErrorCode.AUTH_EMAIL_NOT_VERIFIED);
        }

        // 3. 비밀번호 암호화
        String encodedPassword = passwordEncoder.encode(request.getPassword());

        // 4. User 엔티티 생성 및 저장
        User user = User.builder()
                .email(email)
                .passwordHash(encodedPassword)
                .displayName(request.getDisplayName())
                .build();

        User savedUser = userRepository.save(user);

        // 5. 인증 완료 상태 삭제 (재사용 방지)
        emailVerificationService.removeVerified(email);

        // 6. 발송 횟수 초기화
        emailVerificationService.clearSendCount(email);

        log.info("회원가입 완료: userId={}, email={}", savedUser.getId(), email);
        return SignupResponseDto.from(savedUser);
    }

    /**
     * 이메일/비밀번호 로그인
     * 1. 이메일로 사용자 조회
     * 2. 비밀번호 검증
     * 3. Access/Refresh Token 발급
     * 4. Refresh Token Redis 저장
     *
     * @param request 로그인 요청 (email, password)
     * @return accessToken, refreshToken, 사용자 정보
     * @throws CustomException 이메일 또는 비밀번호 불일치 시
     */
    @Transactional
    public LoginResponseDto login(LoginRequestDto request) {
        // 1. 이메일로 사용자 조회 (이메일/비밀번호 중 어떤 것이 틀렸는지 구분하지 않음 → 보안)
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.warn("로그인 실패 - 존재하지 않는 이메일: {}", request.getEmail());
                    return new CustomException(ErrorCode.AUTH_LOGIN_FAILED);
                });

        // 2. 비밀번호 검증 (BCrypt: 입력 평문 vs DB 해시값 비교)
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            log.warn("로그인 실패 - 비밀번호 불일치: userId={}", user.getId());
            throw new CustomException(ErrorCode.AUTH_LOGIN_FAILED);
        }

        // user 상태변경
        user.goOnline();

        // 3. JWT 토큰 생성
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail());  // 30분
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());                  // 7일

        // 4. RefreshToken을 Redis에 저장 (키: "refresh:{userId}", 만료: 7일)
        //    → 기존 토큰이 있으면 덮어씀 (동시 로그인 시 마지막 토큰만 유효)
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
}
