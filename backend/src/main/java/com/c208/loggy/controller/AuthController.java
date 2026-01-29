package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * 인증 관련 API 컨트롤러
 * - 이메일 중복 확인
 * - 인증 코드 발송/확인
 * - 회원가입
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "인증 API")
public class AuthController {

    private final AuthService authService;

    /**
     * 이메일 중복 확인 API
     * - 회원가입 전 이메일 사용 가능 여부 확인
     */
    @GetMapping("/check-email")
    @Operation(summary = "이메일 중복 확인", description = "회원가입 전 이메일 사용 가능 여부를 확인합니다.")
    public ResponseEntity<ApiResponseDto<EmailCheckResponseDto>> checkEmail(
            @RequestParam @Email(message = "올바른 이메일 형식이 아닙니다.") String email) {

        EmailCheckResponseDto response = authService.checkEmail(email);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    /**
     * 인증 코드 발송 API
     * - 입력된 이메일로 6자리 인증 코드 발송
     * - 시간당 5회 제한
     */
    @PostMapping("/email/send-code")
    @Operation(summary = "인증 코드 발송", description = "입력된 이메일로 6자리 인증 코드를 발송합니다. 시간당 5회로 제한됩니다.")
    public ResponseEntity<ApiResponseDto<SendCodeResponseDto>> sendCode(
            @Valid @RequestBody SendCodeRequestDto request) {

        SendCodeResponseDto response = authService.sendVerificationCode(request.getEmail());
        return ResponseEntity.ok(ApiResponseDto.success(response, "인증 코드가 발송되었습니다"));
    }

    /**
     * 인증 코드 확인 API
     * - 발송된 인증 코드 검증
     * - 코드는 5분간 유효
     */
    @PostMapping("/email/verify-code")
    @Operation(summary = "인증 코드 확인", description = "발송된 인증 코드를 검증합니다. 코드는 5분간 유효합니다.")
    public ResponseEntity<ApiResponseDto<VerifyCodeResponseDto>> verifyCode(
            @Valid @RequestBody VerifyCodeRequestDto request) {

        VerifyCodeResponseDto response = authService.verifyCode(
                request.getEmail(),
                request.getCode()
        );
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    /**
     * 로그인 API
     * - 이메일/비밀번호로 로그인
     * - Access Token + Refresh Token 발급
     *
     * 흐름: 이메일 조회 → 비밀번호 검증 → JWT 발급 → RefreshToken Redis 저장
     * 성공: 200 + { accessToken, refreshToken, user }
     * 실패: 401 (AUTH-401-1) — 이메일 미존재 또는 비밀번호 불일치
     */
    @PostMapping("/login")
    @Operation(summary = "로그인", description = "이메일과 비밀번호로 로그인하여 JWT 토큰을 발급받습니다.")
    public ResponseEntity<ApiResponseDto<LoginResponseDto>> login(
            @Valid @RequestBody LoginRequestDto request) {

        LoginResponseDto response = authService.login(request);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    /**
     * 소셜 로그인 API
     * - Google ID Token으로 소셜 로그인
     * - 신규 사용자 자동 생성, 기존 이메일 계정 자동 연결
     */
    @PostMapping("/social/login")
    @Operation(summary = "소셜 로그인", description = "Google ID Token으로 소셜 로그인하여 JWT 토큰을 발급받습니다.")
    public ResponseEntity<ApiResponseDto<LoginResponseDto>> socialLogin(
            @Valid @RequestBody SocialLoginRequestDto request) {

        LoginResponseDto response = authService.socialLogin(request);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    /**
     * 회원가입 API
     * - 이메일 인증 완료 후에만 가입 가능
     * - 비밀번호는 암호화되어 저장
     */
    @PostMapping("/signup")
    @Operation(summary = "회원가입", description = "이메일 인증 완료 후 회원가입을 진행합니다.")
    public ResponseEntity<ApiResponseDto<SignupResponseDto>> signup(
            @Valid @RequestBody SignupRequestDto request) {

        SignupResponseDto response = authService.signup(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success(response));
    }

    /**
     * AUTH-07: 로그아웃 API
     * - Redis에서 RefreshToken 삭제, User 상태를 OFFLINE으로 변경
     */
    @PostMapping("/logout")
    @Operation(summary = "로그아웃", description = "로그아웃하여 RefreshToken을 삭제하고 상태를 OFFLINE으로 변경합니다.")
    public ResponseEntity<ApiResponseDto<Void>> logout(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        authService.logout(userDetails.getUser().getId());
        return ResponseEntity.ok(ApiResponseDto.successMsg("로그아웃 되었습니다"));
    }

    /**
     * AUTH-08: 토큰 갱신 API
     * - RefreshToken으로 새 AccessToken 발급
     */
    @PostMapping("/refresh")
    @Operation(summary = "토큰 갱신", description = "RefreshToken으로 새 AccessToken을 발급받습니다.")
    public ResponseEntity<ApiResponseDto<RefreshTokenResponseDto>> refresh(
            @Valid @RequestBody RefreshTokenRequestDto request) {

        RefreshTokenResponseDto response = authService.refresh(request);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    /**
     * AUTH-09: 비밀번호 찾기 요청 API
     * - 이메일로 비밀번호 재설정 링크 발송
     */
    @PostMapping("/password/request-reset")
    @Operation(summary = "비밀번호 찾기 요청", description = "이메일로 비밀번호 재설정 링크를 발송합니다.")
    public ResponseEntity<ApiResponseDto<PasswordResetResponseDto>> requestPasswordReset(
            @Valid @RequestBody PasswordResetRequestDto request) {

        PasswordResetResponseDto response = authService.requestPasswordReset(request);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    /**
     * AUTH-10: 비밀번호 재설정 API
     * - 토큰과 새 비밀번호로 비밀번호 재설정
     */
    @PostMapping("/password/reset")
    @Operation(summary = "비밀번호 재설정", description = "재설정 토큰과 새 비밀번호로 비밀번호를 재설정합니다.")
    public ResponseEntity<ApiResponseDto<Void>> resetPassword(
            @Valid @RequestBody PasswordResetDto request) {

        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponseDto.successMsg("비밀번호가 재설정되었습니다"));
    }

    /**
     * AUTH-11: 비밀번호 변경 API
     * - 현재 비밀번호 확인 후 새 비밀번호로 변경
     */
    @PostMapping("/password/change")
    @Operation(summary = "비밀번호 변경", description = "현재 비밀번호를 확인한 후 새 비밀번호로 변경합니다.")
    public ResponseEntity<ApiResponseDto<Void>> changePassword(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody PasswordChangeRequestDto request) {

        authService.changePassword(userDetails.getUser().getId(), request);
        return ResponseEntity.ok(ApiResponseDto.successMsg("비밀번호가 변경되었습니다"));
    }

    /**
     * AUTH-12: 사용자 상태 변경 API
     * - 사용자 상태를 변경 (ONLINE/OFFLINE/MEETING/EMPTY)
     */
    @PostMapping("/status")
    @Operation(summary = "상태 변경", description = "사용자 상태를 변경합니다. (ONLINE/OFFLINE/MEETING/EMPTY)")
    public ResponseEntity<ApiResponseDto<UserStatusResponseDto>> changeStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UserStatusChangeRequestDto request) {

        UserStatusResponseDto response = authService.changeStatus(userDetails.getUser().getId(), request);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }
}
