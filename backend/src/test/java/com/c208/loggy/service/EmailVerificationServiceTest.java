package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    @InjectMocks
    private EmailVerificationService emailVerificationService;

    @Mock
    private StringRedisTemplate redisTemplate;

    // 발송 횟수 초과면 AUTH_SEND_LIMIT_EXCEEDED
    @Test
    void checkAndIncrementSendCount_Exceeded_ThrowsException() {
        ValueOperations<String, String> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("email:sendcount:test@example.com")).thenReturn("5");

        assertThatThrownBy(() -> emailVerificationService.checkAndIncrementSendCount("test@example.com"))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_SEND_LIMIT_EXCEEDED);
    }

    // 이메일 발송 카운트: 정상 증가 처리
    @Test
    void checkAndIncrementSendCount_Success_Increments() {
        ValueOperations<String, String> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("email:sendcount:test@example.com")).thenReturn("1");

        emailVerificationService.checkAndIncrementSendCount("test@example.com");

        verify(valueOps).set(eq("email:sendcount:test@example.com"), eq("2"), eq(Duration.ofHours(1)));
    }
}
