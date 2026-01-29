package com.c208.loggy.controller;

import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.LoginRequestDto;
import com.c208.loggy.dto.request.SendCodeRequestDto;
import com.c208.loggy.dto.request.SignupRequestDto;
import com.c208.loggy.dto.request.VerifyCodeRequestDto;
import com.c208.loggy.dto.response.EmailCheckResponseDto;
import com.c208.loggy.dto.response.LoginResponseDto;
import com.c208.loggy.dto.response.SendCodeResponseDto;
import com.c208.loggy.dto.response.SignupResponseDto;
import com.c208.loggy.dto.response.VerifyCodeResponseDto;
import com.c208.loggy.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
}
