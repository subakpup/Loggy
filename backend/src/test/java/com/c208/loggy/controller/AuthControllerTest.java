package com.c208.loggy.controller;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.GlobalExceptionHandler;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.service.AuthService;
import com.c208.loggy.testsupport.TestAuth;
import com.c208.loggy.testsupport.BaseWebMvcTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Auth API controller tests (AUTH-01~11): check-email, email code, login/social, signup/logout, refresh, password flows.
@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class AuthControllerTest extends BaseWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    // 이메일 중복 확인: 정상 요청 성공
    @Test
    void checkEmail_success() throws Exception {
        when(authService.checkEmail("user@test.com")).thenReturn(EmailCheckResponseDto.of(true));

        mockMvc.perform(get("/api/v1/auth/check-email")
                        .param("email", "user@test.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 이메일 중복 확인: 잘못된 이메일이면 400 반환
    @Test
    void checkEmail_invalidEmail_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/auth/check-email")
                        .param("email", "not-email"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 인증 코드 발송: 정상 요청 성공
    @Test
    void sendCode_success() throws Exception {
        when(authService.sendVerificationCode("user@test.com"))
                .thenReturn(SendCodeResponseDto.of(300));

        mockMvc.perform(post("/api/v1/auth/email/send-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", "user@test.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 인증 코드 발송: 잘못된 이메일이면 400 반환
    @Test
    void sendCode_invalidEmail_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/email/send-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", "not-email"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 인증 코드 검증: 정상 요청 성공
    @Test
    void verifyCode_success() throws Exception {
        when(authService.verifyCode("user@test.com", "123456"))
                .thenReturn(VerifyCodeResponseDto.of(true));

        mockMvc.perform(post("/api/v1/auth/email/verify-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", "user@test.com", "code", "123456"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 인증 코드 검증: 빈 코드이면 400 반환
    @Test
    void verifyCode_blankCode_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/email/verify-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", "user@test.com", "code", ""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 인증 코드 검증: 잘못된 길이이면 400 반환
    @Test
    void verifyCode_invalidLength_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/email/verify-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", "user@test.com", "code", "12345"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 로그인: 정상 요청 성공
    @Test
    void login_success() throws Exception {
        LoginResponseDto response = LoginResponseDto.builder()
                .accessToken("access")
                .refreshToken("refresh")
                .user(LoginResponseDto.UserInfo.builder()
                        .id(1L)
                        .displayName("User1")
                        .status("ONLINE")
                        .build())
                .build();
        when(authService.login(any(LoginRequestDto.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", "user@test.com", "password", "password1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 로그인: 잘못된 이메일이면 400 반환
    @Test
    void login_invalidEmail_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", "not-email", "password", "password1"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 소셜 로그인: 정상 요청 성공
    @Test
    void socialLogin_success() throws Exception {
        LoginResponseDto response = LoginResponseDto.builder()
                .accessToken("access")
                .refreshToken("refresh")
                .user(LoginResponseDto.UserInfo.builder()
                        .id(1L)
                        .displayName("User1")
                        .status("ONLINE")
                        .build())
                .build();
        when(authService.socialLogin(any(SocialLoginRequestDto.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/social/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("idToken", "token", "provider", "GOOGLE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 소셜 로그인: 토큰 누락이면 400 반환
    @Test
    void socialLogin_blankToken_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/social/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("idToken", "", "provider", "GOOGLE"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 회원가입: 정상 요청 성공
    @Test
    void signup_success() throws Exception {
        SignupResponseDto response = SignupResponseDto.builder()
                .userId(1L)
                .email("user@test.com")
                .displayName("User1")
                .build();
        when(authService.signup(any(SignupRequestDto.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of(
                                        "email", "user@test.com",
                                        "password", "password1",
                                        "displayName", "User1"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 회원가입: 비밀번호 길이 부족이면 400 반환
    @Test
    void signup_shortPassword_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of(
                                        "email", "user@test.com",
                                        "password", "short7",
                                        "displayName", "User1"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 로그아웃: 정상 요청 성공
    @Test
    void logout_success() throws Exception {
        doNothing().when(authService).logout(1L);

        mockMvc.perform(post("/api/v1/auth/logout")
                        .with(TestAuth.user(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 토큰 갱신: 정상 요청 성공
    @Test
    void refresh_success() throws Exception {
        when(authService.refresh(any(RefreshTokenRequestDto.class)))
                .thenReturn(RefreshTokenResponseDto.of("newAccess"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("refreshToken", "refresh"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 토큰 갱신: 토큰 누락이면 400 반환
    @Test
    void refresh_blankToken_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("refreshToken", ""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 비밀번호 재설정 요청: 정상 요청 성공
    @Test
    void requestPasswordReset_success() throws Exception {
        when(authService.requestPasswordReset(any(PasswordResetRequestDto.class)))
                .thenReturn(PasswordResetResponseDto.of(600));

        mockMvc.perform(post("/api/v1/auth/password/forgot")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", "user@test.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 비밀번호 재설정 요청: 잘못된 이메일이면 400 반환
    @Test
    void requestPasswordReset_invalidEmail_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/password/forgot")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", "bad"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 비밀번호 재설정: 정상 요청 성공
    @Test
    void resetPassword_success() throws Exception {
        doNothing().when(authService).resetPassword(any(PasswordResetDto.class));

        mockMvc.perform(post("/api/v1/auth/password/reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("token", "token", "newPassword", "newpass"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 비밀번호 재설정: 토큰 누락이면 400 반환
    @Test
    void resetPassword_blankToken_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/password/reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("token", "", "newPassword", "newpass"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 비밀번호 변경: 정상 요청 성공
    @Test
    void changePassword_success() throws Exception {
        doNothing().when(authService).changePassword(eq(1L), any(PasswordChangeRequestDto.class));

        mockMvc.perform(put("/api/v1/auth/password")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("currentPassword", "current", "newPassword", "newpass"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // 비밀번호 변경: 현재 비밀번호 누락이면 400 반환
    @Test
    void changePassword_blankCurrent_returns400() throws Exception {
        mockMvc.perform(put("/api/v1/auth/password")
                        .with(TestAuth.user(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("currentPassword", "", "newPassword", "newpass"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.COMMON_INVALID_INPUT.getCode()));
    }

    // 로그인: 서비스 예외 시 커스텀 에러 코드 반환
    @Test
    void login_serviceError_returnsCustomCode() throws Exception {
        when(authService.login(any(LoginRequestDto.class)))
                .thenThrow(new CustomException(ErrorCode.AUTH_LOGIN_FAILED));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", "user@test.com", "password", "wrongpass"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.AUTH_LOGIN_FAILED.getCode()));
    }
}
