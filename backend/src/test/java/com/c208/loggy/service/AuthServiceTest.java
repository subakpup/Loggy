package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.config.security.jwt.JwtTokenProvider;
import com.c208.loggy.dto.request.*;
import com.c208.loggy.entity.User;
import com.c208.loggy.repository.AuthIdentityRepository;
import com.c208.loggy.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @InjectMocks
    private AuthService authService;

    @Mock
    private UserRepository userRepository;
    @Mock
    private AuthIdentityRepository authIdentityRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private EmailService emailService;
    @Mock
    private EmailVerificationService emailVerificationService;
    @Mock
    private GoogleOAuthService googleOAuthService;
    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    // 인증 코드 발송: 이미 가입된 이메일이면 AUTH_EMAIL_DUPLICATED
    @Test
    void sendVerificationCode_DuplicatedEmail_ThrowsException() {
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.sendVerificationCode("test@example.com"))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_EMAIL_DUPLICATED);
    }

    // 인증 코드 발송: 발송 제한 초과면 AUTH_SEND_LIMIT_EXCEEDED
    @Test
    void sendVerificationCode_SendLimitExceeded_ThrowsException() {
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        doThrow(new CustomException(ErrorCode.AUTH_SEND_LIMIT_EXCEEDED))
                .when(emailVerificationService)
                .checkAndIncrementSendCount("test@example.com");

        assertThatThrownBy(() -> authService.sendVerificationCode("test@example.com"))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_SEND_LIMIT_EXCEEDED);
    }

    // 인증 코드 검증: 저장된 코드가 없으면 AUTH_CODE_EXPIRED
    @Test
    void verifyCode_Expired_ThrowsException() {
        when(emailVerificationService.hasStoredCode("test@example.com")).thenReturn(false);

        assertThatThrownBy(() -> authService.verifyCode("test@example.com", "123456"))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_CODE_EXPIRED);
    }

    // 인증 코드 검증: 코드 불일치면 AUTH_INVALID_CODE
    @Test
    void verifyCode_Invalid_ThrowsException() {
        when(emailVerificationService.hasStoredCode("test@example.com")).thenReturn(true);
        when(emailVerificationService.verifyCode("test@example.com", "123456")).thenReturn(false);

        assertThatThrownBy(() -> authService.verifyCode("test@example.com", "123456"))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_INVALID_CODE);
    }

    // 회원가입: 이메일 중복이면 AUTH_EMAIL_DUPLICATED
    @Test
    void signup_DuplicatedEmail_ThrowsException() {
        SignupRequestDto request = mock(SignupRequestDto.class);
        when(request.getEmail()).thenReturn("test@example.com");
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.signup(request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_EMAIL_DUPLICATED);
    }

    // 회원가입: 이메일 미인증이면 AUTH_EMAIL_NOT_VERIFIED
    @Test
    void signup_NotVerified_ThrowsException() {
        SignupRequestDto request = mock(SignupRequestDto.class);
        when(request.getEmail()).thenReturn("test@example.com");
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(emailVerificationService.isVerified("test@example.com")).thenReturn(false);

        assertThatThrownBy(() -> authService.signup(request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_EMAIL_NOT_VERIFIED);
    }

    // 로그인: 이메일이 없으면 AUTH_LOGIN_FAILED
    @Test
    void login_UserNotFound_ThrowsException() {
        LoginRequestDto request = mock(LoginRequestDto.class);
        when(request.getEmail()).thenReturn("test@example.com");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_LOGIN_FAILED);
    }

    // 로그인: 소셜 전용 계정이면 AUTH_SOCIAL_ONLY_ACCOUNT
    @Test
    void login_SocialOnlyAccount_ThrowsException() {
        LoginRequestDto request = mock(LoginRequestDto.class);
        when(request.getEmail()).thenReturn("test@example.com");
        User user = User.builder()
                .email("test@example.com")
                .passwordHash(null)
                .displayName("user")
                .build();
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_SOCIAL_ONLY_ACCOUNT);
    }

    // 로그인: 비밀번호 불일치면 AUTH_LOGIN_FAILED
    @Test
    void login_PasswordMismatch_ThrowsException() {
        LoginRequestDto request = mock(LoginRequestDto.class);
        when(request.getEmail()).thenReturn("test@example.com");
        when(request.getPassword()).thenReturn("password");
        User user = User.builder()
                .email("test@example.com")
                .passwordHash("hash")
                .displayName("user")
                .build();
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_LOGIN_FAILED);
    }

    // 토큰 갱신: RefreshToken JWT 검증 실패면 AUTH_TOKEN_INVALID
    @Test
    void refresh_InvalidToken_ThrowsException() {
        RefreshTokenRequestDto request = mock(RefreshTokenRequestDto.class);
        when(request.getRefreshToken()).thenReturn("bad-token");
        when(jwtTokenProvider.validateToken("bad-token")).thenReturn(false);

        assertThatThrownBy(() -> authService.refresh(request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_TOKEN_INVALID);
    }

    // 토큰 갱신: Redis에 토큰 없으면 AUTH_REFRESH_TOKEN_NOT_FOUND
    @Test
    void refresh_TokenNotFound_ThrowsException() {
        RefreshTokenRequestDto request = mock(RefreshTokenRequestDto.class);
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(request.getRefreshToken()).thenReturn("token");
        when(jwtTokenProvider.validateToken("token")).thenReturn(true);
        when(jwtTokenProvider.getUserIdFromToken("token")).thenReturn(1L);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("refresh:1")).thenReturn(null);

        assertThatThrownBy(() -> authService.refresh(request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_REFRESH_TOKEN_NOT_FOUND);
    }

    // 토큰 갱신: Redis 저장 토큰 불일치면 AUTH_REFRESH_TOKEN_MISMATCH
    @Test
    void refresh_TokenMismatch_ThrowsException() {
        RefreshTokenRequestDto request = mock(RefreshTokenRequestDto.class);
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(request.getRefreshToken()).thenReturn("token");
        when(jwtTokenProvider.validateToken("token")).thenReturn(true);
        when(jwtTokenProvider.getUserIdFromToken("token")).thenReturn(1L);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("refresh:1")).thenReturn("different-token");

        assertThatThrownBy(() -> authService.refresh(request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_REFRESH_TOKEN_MISMATCH);
    }

    // 토큰 갱신: 사용자 미존재면 USER_NOT_FOUND
    @Test
    void refresh_UserNotFound_ThrowsException() {
        RefreshTokenRequestDto request = mock(RefreshTokenRequestDto.class);
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(request.getRefreshToken()).thenReturn("token");
        when(jwtTokenProvider.validateToken("token")).thenReturn(true);
        when(jwtTokenProvider.getUserIdFromToken("token")).thenReturn(1L);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("refresh:1")).thenReturn("token");
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refresh(request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // 비밀번호 재설정 요청: 사용자 미존재면 AUTH_PASSWORD_RESET_USER_NOT_FOUND
    @Test
    void requestPasswordReset_UserNotFound_ThrowsException() {
        PasswordResetRequestDto request = mock(PasswordResetRequestDto.class);
        when(request.getEmail()).thenReturn("test@example.com");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.requestPasswordReset(request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_PASSWORD_RESET_USER_NOT_FOUND);
    }

    // 비밀번호 재설정 요청: 소셜 전용 계정이면 AUTH_SOCIAL_ONLY_ACCOUNT
    @Test
    void requestPasswordReset_SocialOnlyAccount_ThrowsException() {
        PasswordResetRequestDto request = mock(PasswordResetRequestDto.class);
        when(request.getEmail()).thenReturn("test@example.com");
        User user = User.builder()
                .email("test@example.com")
                .passwordHash(null)
                .displayName("user")
                .build();
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.requestPasswordReset(request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_SOCIAL_ONLY_ACCOUNT);
    }

    // 비밀번호 재설정: 토큰이 없으면 AUTH_PASSWORD_RESET_TOKEN_INVALID
    @Test
    void resetPassword_InvalidToken_ThrowsException() {
        PasswordResetDto request = mock(PasswordResetDto.class);
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(request.getToken()).thenReturn("token");
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("password:reset:token")).thenReturn(null);

        assertThatThrownBy(() -> authService.resetPassword(request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_PASSWORD_RESET_TOKEN_INVALID);
    }

    // 비밀번호 재설정: 사용자 미존재면 USER_NOT_FOUND
    @Test
    void resetPassword_UserNotFound_ThrowsException() {
        PasswordResetDto request = mock(PasswordResetDto.class);
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(request.getToken()).thenReturn("token");
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("password:reset:token")).thenReturn("1");
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.resetPassword(request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // 비밀번호 변경: 사용자 미존재면 USER_NOT_FOUND
    @Test
    void changePassword_UserNotFound_ThrowsException() {
        PasswordChangeRequestDto request = mock(PasswordChangeRequestDto.class);
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.changePassword(1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // 비밀번호 변경: 소셜 전용 계정이면 AUTH_SOCIAL_ONLY_ACCOUNT
    @Test
    void changePassword_SocialOnlyAccount_ThrowsException() {
        PasswordChangeRequestDto request = mock(PasswordChangeRequestDto.class);
        User user = User.builder()
                .email("test@example.com")
                .passwordHash(null)
                .displayName("user")
                .build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.changePassword(1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_SOCIAL_ONLY_ACCOUNT);
    }

    // 비밀번호 변경: 현재 비밀번호 불일치면 AUTH_PASSWORD_INCORRECT
    @Test
    void changePassword_IncorrectPassword_ThrowsException() {
        PasswordChangeRequestDto request = mock(PasswordChangeRequestDto.class);
        when(request.getCurrentPassword()).thenReturn("old");
        User user = User.builder()
                .email("test@example.com")
                .passwordHash("hash")
                .displayName("user")
                .build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("old", "hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.changePassword(1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.AUTH_PASSWORD_INCORRECT);
    }
}
