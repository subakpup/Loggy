package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;

/**
 * 이메일 인증 코드 관리 서비스
 * - Redis를 사용하여 인증 코드 저장/검증
 * - Rate Limiting으로 무분별한 발송 방지
 * - 인증 완료 상태 관리
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailVerificationService {

    // Spring Data Redis 에서 제공하는 클래스
    // RedisTemplate<String, String>의 특화된 버전.
    // 키와 값 모두 문자열로 처리되어 직렬화 설정 없이 바로 사용할 수 있다.
    private final StringRedisTemplate redisTemplate;

    private static final String CODE_PREFIX = "email:code:";      // 인증 코드 저장 키
    private static final String VERIFIED_PREFIX = "email:verified:"; // 인증 완료 상태 키
    private static final String SEND_COUNT_PREFIX = "email:sendcount:"; // 발송 횟수 키
    private static final String PASSWORD_RESET_PREFIX = "password:reset:"; // 비밀번호 재설정 코드 키
    private static final int CODE_LENGTH = 6;
    private static final int MAX_SEND_COUNT = 5; // 시간당 최대 발송 횟수
    private static final Duration CODE_EXPIRATION = Duration.ofMinutes(5);  // 5분
    private static final Duration SEND_COUNT_EXPIRATION = Duration.ofHours(1); // 1시간

    /**
     * 6자리 인증 코드 생성 및 Redis 저장
     * - 기존 코드가 있으면 덮어씀 (재발송 시)
     * - 5분 후 자동 만료
     *
     * @param email 인증할 이메일
     * @return 생성된 6자리 인증 코드
     */
    public String generateAndSaveCode(String email) {
        String code = generateCode();
        redisTemplate.opsForValue().set(
                CODE_PREFIX + email,
                code,
                CODE_EXPIRATION
        );
        log.info("인증 코드 생성 완료: email={}", email);
        return code;
    }

    /**
     * Rate Limiting: 발송 횟수 확인 및 증가
     * - 시간당 최대 5회로 제한
     * - 1시간 후 카운트 자동 초기화
     *
     * @param email 확인할 이메일
     * @throws CustomException 시간당 발송 횟수(5회) 초과 시
     */
    public void checkAndIncrementSendCount(String email) {
        String key = SEND_COUNT_PREFIX + email;
        String countStr = redisTemplate.opsForValue().get(key);
        int count = countStr != null ? Integer.parseInt(countStr) : 0;

        if (count >= MAX_SEND_COUNT) {
            log.warn("이메일 발송 횟수 초과: email={}, count={}", email, count);
            throw new CustomException(ErrorCode.AUTH_SEND_LIMIT_EXCEEDED);
        }

        redisTemplate.opsForValue().set(key, String.valueOf(count + 1), SEND_COUNT_EXPIRATION);
        log.debug("이메일 발송 횟수 증가: email={}, count={}", email, count + 1);
    }

    /**
     * 발송 횟수 초기화 (회원가입 완료 시 호출)
     */
    public void clearSendCount(String email) {
        redisTemplate.delete(SEND_COUNT_PREFIX + email);
        log.debug("이메일 발송 횟수 초기화: email={}", email);
    }

    /**
     * 저장된 인증 코드 존재 여부 확인 (만료/불일치 구분용)
     */
    public boolean hasStoredCode(String email) {
        return redisTemplate.opsForValue().get(CODE_PREFIX + email) != null;
    }

    /**
     * 인증 코드 검증
     * - 성공 시: 코드 삭제 + 인증 완료 상태 저장 (30분 유효)
     * - 실패 시: 코드 유지 (재시도 가능)
     *
     * @param email 검증할 이메일
     * @param code  사용자가 입력한 인증 코드
     * @return true: 성공, false: 실패 또는 만료
     */
    public boolean verifyCode(String email, String code) {
        String key = CODE_PREFIX + email;
        String savedCode = redisTemplate.opsForValue().get(key);

        if (savedCode == null) {
            return false;  // 만료됨
        }

        if (savedCode.equals(code)) {
            redisTemplate.delete(key);  // 사용된 코드 삭제
            markAsVerified(email);      // 인증 완료 표시
            return true;
        }

        return false;  // 코드 불일치
    }

    /**
     * 이메일 인증 완료 상태 저장
     * - 30분간 유효 (회원가입 완료 시간 확보)
     * - 회원가입 완료 시 removeVerified()로 삭제
     */
    private void markAsVerified(String email) {
        redisTemplate.opsForValue().set(
                VERIFIED_PREFIX + email,
                "true",
                Duration.ofMinutes(30)
        );
    }

    /**
     * 이메일 인증 완료 여부 확인
     */
    public boolean isVerified(String email) {
        return "true".equals(redisTemplate.opsForValue().get(VERIFIED_PREFIX + email));
    }

    /**
     * 인증 완료 상태 삭제 (회원가입 완료 후 호출)
     */
    public void removeVerified(String email) {
        redisTemplate.delete(VERIFIED_PREFIX + email);
    }

    /**
     * 비밀번호 재설정용 6자리 코드 생성 및 Redis 저장
     * - 회원가입 인증 코드(email:code:)와 키를 분리
     * - 5분 후 자동 만료
     *
     * @param email 비밀번호 재설정할 이메일
     * @return 생성된 6자리 인증 코드
     */
    public String generateAndSavePasswordResetCode(String email) {
        String code = generateCode();
        redisTemplate.opsForValue().set(
                PASSWORD_RESET_PREFIX + email,
                code,
                CODE_EXPIRATION
        );
        log.info("비밀번호 재설정 코드 생성 완료: email={}", email);
        return code;
    }

    /**
     * 비밀번호 재설정 코드 검증
     * - 성공 시: 코드 삭제
     * - 실패 시: 코드 유지 (재시도 가능)
     *
     * @param email 검증할 이메일
     * @param code  사용자가 입력한 인증 코드
     * @return true: 성공, false: 실패 또는 만료
     */
    public boolean verifyPasswordResetCode(String email, String code) {
        String key = PASSWORD_RESET_PREFIX + email;
        String savedCode = redisTemplate.opsForValue().get(key);

        if (savedCode == null) {
            return false;  // 만료됨
        }

        if (savedCode.equals(code)) {
            redisTemplate.delete(key);  // 사용된 코드 삭제
            return true;
        }

        return false;  // 코드 불일치
    }

    /**
     * 비밀번호 재설정 코드 존재 여부 확인
     */
    public boolean hasPasswordResetCode(String email) {
        return redisTemplate.opsForValue().get(PASSWORD_RESET_PREFIX + email) != null;
    }

    /**
     * 6자리 숫자 코드 생성
     */
    private String generateCode() {
        SecureRandom random = new SecureRandom();
        int code = random.nextInt(900000) + 100000;  // 100000 ~ 999999
        return String.valueOf(code);
    }
}