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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Field;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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

    // 이메일 중복 확인: 미존재면 available=true
    @Test
    void checkEmail_Available_ReturnsTrue() {
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);

        EmailCheckResponseDto response = authService.checkEmail("test@example.com");

        assertThat(response.isAvailable()).isTrue();
    }

    // 인증 코드 발송: 정상 발송 및 만료초 반환
    @Test
    void sendVerificationCode_Success_ReturnsExpiration() {
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(emailVerificationService.generateAndSaveCode("test@example.com")).thenReturn("123456");

        SendCodeResponseDto response = authService.sendVerificationCode("test@example.com");

        assertThat(response.getExpiresIn()).isEqualTo(300);
        verify(emailService, times(1)).sendVerificationCode("test@example.com", "123456");
    }

    // 인증 코드 검증: 정상 코드면 verified=true
    @Test
    void verifyCode_Success_ReturnsVerifiedTrue() {
        when(emailVerificationService.hasStoredCode("test@example.com")).thenReturn(true);
        when(emailVerificationService.verifyCode("test@example.com", "123456")).thenReturn(true);

        VerifyCodeResponseDto response = authService.verifyCode("test@example.com", "123456");

        assertThat(response.isVerified()).isTrue();
    }

    // 회원가입: 정상 가입 처리
    @Test
    void signup_Success_ReturnsUser() {
        SignupRequestDto request = mock(SignupRequestDto.class);
        when(request.getEmail()).thenReturn("test@example.com");
        when(request.getPassword()).thenReturn("password");
        when(request.getDisplayName()).thenReturn("user");
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(emailVerificationService.isVerified("test@example.com")).thenReturn(true);
        when(passwordEncoder.encode("password")).thenReturn("hash");

        User savedUser = User.builder()
                .email("test@example.com")
                .passwordHash("hash")
                .displayName("user")
                .build();
        setId(savedUser, 1L);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        SignupResponseDto response = authService.signup(request);

        assertThat(response.getUserId()).isEqualTo(1L);
        verify(emailVerificationService, times(1)).removeVerified("test@example.com");
        verify(emailVerificationService, times(1)).clearSendCount("test@example.com");
    }

    // 로그인: 토큰 발급 및 ONLINE 상태 변경
    @Test
    void login_Success_ReturnsTokensAndOnline() {
        LoginRequestDto request = mock(LoginRequestDto.class);
        when(request.getEmail()).thenReturn("test@example.com");
        when(request.getPassword()).thenReturn("password");
        User user = User.builder()
                .email("test@example.com")
                .passwordHash("hash")
                .displayName("user")
                .build();
        setId(user, 1L);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "hash")).thenReturn(true);
        when(jwtTokenProvider.generateAccessToken(1L, "test@example.com")).thenReturn("access");
        when(jwtTokenProvider.generateRefreshToken(1L)).thenReturn("refresh");
        when(jwtTokenProvider.getRefreshTokenExpiration()).thenReturn(1000L);
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);

        LoginResponseDto response = authService.login(request);

        assertThat(response.getAccessToken()).isEqualTo("access");
        assertThat(response.getRefreshToken()).isEqualTo("refresh");
        assertThat(user.getStatus().name()).isEqualTo("ONLINE");
        verify(valueOps, times(1)).set(eq("refresh:1"), eq("refresh"), eq(1000L), eq(TimeUnit.MILLISECONDS));
    }

    // 소셜 로그인: 기존 Identity는 토큰 발급
    @Test
    void socialLogin_ExistingIdentity_ReturnsTokens() {
        SocialLoginRequestDto request = new SocialLoginRequestDto();
        setField(request, "provider", "GOOGLE");
        setField(request, "idToken", "token");

        GoogleOAuthService.GoogleUserInfo info =
                new GoogleOAuthService.GoogleUserInfo("test@example.com", "sub");
        when(googleOAuthService.verifyIdToken("token")).thenReturn(info);

        User user = User.builder()
                .email("test@example.com")
                .passwordHash(null)
                .displayName("user")
                .build();
        setId(user, 1L);
        AuthIdentity identity = AuthIdentity.builder()
                .user(user)
                .provider(OAuthProvider.GOOGLE)
                .providerUserId("sub")
                .build();
        when(authIdentityRepository.findByProviderAndProviderUserId(OAuthProvider.GOOGLE, "sub"))
                .thenReturn(Optional.of(identity));
        when(jwtTokenProvider.generateAccessToken(1L, "test@example.com")).thenReturn("access");
        when(jwtTokenProvider.generateRefreshToken(1L)).thenReturn("refresh");
        when(jwtTokenProvider.getRefreshTokenExpiration()).thenReturn(1000L);
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);

        LoginResponseDto response = authService.socialLogin(request);

        assertThat(response.getAccessToken()).isEqualTo("access");
        assertThat(user.getStatus().name()).isEqualTo("ONLINE");
        verify(valueOps, times(1)).set(eq("refresh:1"), eq("refresh"), eq(1000L), eq(TimeUnit.MILLISECONDS));
    }

    // 로그아웃: Refresh 토큰 삭제 및 OFFLINE
    @Test
    void logout_Success_DeletesRefreshToken() {
        User user = User.builder()
                .email("test@example.com")
                .passwordHash("hash")
                .displayName("user")
                .build();
        setId(user, 1L);
        user.goOnline();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        authService.logout(1L);

        assertThat(user.getStatus().name()).isEqualTo("OFFLINE");
        verify(redisTemplate, times(1)).delete("refresh:1");
    }

    // 토큰 갱신: 새 access 토큰 반환
    @Test
    void refresh_Success_ReturnsNewAccessToken() {
        RefreshTokenRequestDto request = mock(RefreshTokenRequestDto.class);
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(request.getRefreshToken()).thenReturn("token");
        when(jwtTokenProvider.validateToken("token")).thenReturn(true);
        when(jwtTokenProvider.getUserIdFromToken("token")).thenReturn(1L);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("refresh:1")).thenReturn("token");
        User user = User.builder()
                .email("test@example.com")
                .passwordHash("hash")
                .displayName("user")
                .build();
        setId(user, 1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jwtTokenProvider.generateAccessToken(1L, "test@example.com")).thenReturn("new-access");

        RefreshTokenResponseDto response = authService.refresh(request);

        assertThat(response.getAccessToken()).isEqualTo("new-access");
    }

    // 비밀번호 재설정 요청: 메일 발송 및 만료초 반환
    @Test
    void requestPasswordReset_Success_SendsEmail() {
        PasswordResetRequestDto request = mock(PasswordResetRequestDto.class);
        when(request.getEmail()).thenReturn("test@example.com");
        User user = User.builder()
                .email("test@example.com")
                .passwordHash("hash")
                .displayName("user")
                .build();
        setId(user, 1L);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);

        PasswordResetResponseDto response = authService.requestPasswordReset(request);

        assertThat(response.getExpirationSeconds()).isEqualTo(1800);
        verify(emailService, times(1)).sendPasswordResetLink(eq("test@example.com"), anyString());
    }

    // 비밀번호 재설정: 비밀번호 업데이트 및 토큰 삭제
    @Test
    void resetPassword_Success_UpdatesPassword() {
        PasswordResetDto request = mock(PasswordResetDto.class);
        when(request.getToken()).thenReturn("token");
        when(request.getNewPassword()).thenReturn("new");
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("password:reset:token")).thenReturn("1");
        User user = User.builder()
                .email("test@example.com")
                .passwordHash("old")
                .displayName("user")
                .build();
        setId(user, 1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("new")).thenReturn("new-hash");

        authService.resetPassword(request);

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        verify(redisTemplate, times(1)).delete("password:reset:token");
        verify(redisTemplate, times(1)).delete("refresh:1");
    }

    // 비밀번호 변경: 비밀번호 업데이트 및 refresh 삭제
    @Test
    void changePassword_Success_UpdatesPassword() {
        PasswordChangeRequestDto request = mock(PasswordChangeRequestDto.class);
        when(request.getCurrentPassword()).thenReturn("old");
        when(request.getNewPassword()).thenReturn("new");
        User user = User.builder()
                .email("test@example.com")
                .passwordHash("old-hash")
                .displayName("user")
                .build();
        setId(user, 1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("old", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("new")).thenReturn("new-hash");

        authService.changePassword(1L, request);

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        verify(redisTemplate, times(1)).delete("refresh:1");
    }

    private static void setId(Object target, Long id) {
        try {
            Field field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to set id via reflection", e);
        }
    }

    private static void setField(Object target, String name, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to set field via reflection", e);
        }
    }
}
