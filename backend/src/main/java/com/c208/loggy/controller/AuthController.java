package com.c208.loggy.controller;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.config.security.jwt.JwtTokenProvider;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 인증 관련 API 컨트롤러
 * - 이메일 중복 확인
 * - 인증 코드 발송/확인
 * - 회원가입
 * - 로그인/로그아웃, 토큰 갱신
 * - 비밀번호 찾기/재설정/변경
 *
 * RefreshToken은 HttpOnly 쿠키로 관리 (XSS 방어)
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Validated
@Tag(name = "Auth", description = "인증 API")
public class AuthController {

    private final AuthService authService;
    private final JwtTokenProvider jwtTokenProvider;

    @Value("${app.cookie.secure:false}")
    private boolean cookieSecure;

    private static final String REFRESH_TOKEN_COOKIE = "refreshToken";
    private static final String REFRESH_TOKEN_PATH = "/api/v1/auth";

    /**
     * RefreshToken HttpOnly 쿠키 생성 헬퍼
     * - httpOnly: JS 접근 차단 (XSS 방어)
     * - secure: 프로덕션에서 HTTPS만 허용
     * - sameSite=Lax: CSRF 방어
     * - path: /api/v1/auth 엔드포인트에서만 전송
     */
    private ResponseCookie createRefreshTokenCookie(String token, long maxAgeSeconds) {
        return ResponseCookie.from(REFRESH_TOKEN_COOKIE, token)
                .httpOnly(true)
                .secure(cookieSecure)
                .path(REFRESH_TOKEN_PATH)
                .maxAge(maxAgeSeconds)
                .sameSite("Lax")
                .build();
    }

    /** RT 쿠키 삭제용 (maxAge=0) */
    private ResponseCookie deleteRefreshTokenCookie() {
        return createRefreshTokenCookie("", 0);
    }

    /**
     * 이메일 중복 확인 API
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
     * - RT를 HttpOnly 쿠키로 설정, 응답 body에는 AT + 사용자 정보만 반환
     */
    @PostMapping("/login")
    @Operation(summary = "로그인", description = "이메일과 비밀번호로 로그인하여 JWT 토큰을 발급받습니다.")
    public ResponseEntity<ApiResponseDto<LoginResponseDto>> login(
            @Valid @RequestBody LoginRequestDto request,
            HttpServletResponse httpResponse) {

        LoginResponseDto response = authService.login(request);

        // RT를 HttpOnly 쿠키로 설정
        long maxAgeSeconds = jwtTokenProvider.getRefreshTokenExpiration() / 1000;
        httpResponse.addHeader("Set-Cookie", createRefreshTokenCookie(response.getRefreshToken(), maxAgeSeconds).toString());

        // 응답 body에서 RT 제거
        LoginResponseDto safeResponse = LoginResponseDto.of(response.getAccessToken(), null, response.getUser());
        return ResponseEntity.ok(ApiResponseDto.success(safeResponse));
    }

    /**
     * 소셜 로그인 API
     * - RT를 HttpOnly 쿠키로 설정
     */
    @PostMapping("/social/login")
    @Operation(summary = "소셜 로그인", description = "Google ID Token으로 소셜 로그인하여 JWT 토큰을 발급받습니다.")
    public ResponseEntity<ApiResponseDto<LoginResponseDto>> socialLogin(
            @Valid @RequestBody SocialLoginRequestDto request,
            HttpServletResponse httpResponse) {

        LoginResponseDto response = authService.socialLogin(request);

        // RT를 HttpOnly 쿠키로 설정
        long maxAgeSeconds = jwtTokenProvider.getRefreshTokenExpiration() / 1000;
        httpResponse.addHeader("Set-Cookie", createRefreshTokenCookie(response.getRefreshToken(), maxAgeSeconds).toString());

        // 응답 body에서 RT 제거
        LoginResponseDto safeResponse = LoginResponseDto.of(response.getAccessToken(), null, response.getUser());
        return ResponseEntity.ok(ApiResponseDto.success(safeResponse));
    }

    /**
     * 회원가입 API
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
     * 로그아웃 API
     * - Redis에서 RT 삭제 + AT 블랙리스트 + RT 쿠키 삭제
     */
    @PostMapping("/logout")
    @Operation(summary = "로그아웃", description = "로그아웃하여 RefreshToken을 삭제하고 상태를 OFFLINE으로 변경합니다.")
    public ResponseEntity<ApiResponseDto<Void>> logout(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            HttpServletResponse httpResponse) {

        // AT 추출 (블랙리스트용)
        String accessToken = null;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            accessToken = authHeader.substring(7);
        }

        authService.logout(userDetails.getUser().getId(), accessToken);

        // RT 쿠키 삭제
        httpResponse.addHeader("Set-Cookie", deleteRefreshTokenCookie().toString());

        return ResponseEntity.ok(ApiResponseDto.successMsg("로그아웃 되었습니다"));
    }

    /**
     * 토큰 갱신 API
     * - HttpOnly 쿠키에서 RT를 읽어 새 AT 발급
     * - RT Rotation: 새 RT도 쿠키로 발급
     */
    @PostMapping("/refresh")
    @Operation(summary = "토큰 갱신", description = "RefreshToken 쿠키로 새 AccessToken을 발급받습니다.")
    public ResponseEntity<ApiResponseDto<RefreshTokenResponseDto>> refresh(
            @CookieValue(name = "refreshToken", required = false) String refreshToken,
            HttpServletResponse httpResponse) {

        if (refreshToken == null || refreshToken.isBlank()) {
            throw new CustomException(ErrorCode.AUTH_REFRESH_TOKEN_NOT_FOUND);
        }

        RefreshTokenResponseDto response = authService.refresh(refreshToken);

        // 새 RT를 HttpOnly 쿠키로 설정 (Rotation)
        if (response.getRefreshToken() != null) {
            long maxAgeSeconds = jwtTokenProvider.getRefreshTokenExpiration() / 1000;
            httpResponse.addHeader("Set-Cookie", createRefreshTokenCookie(response.getRefreshToken(), maxAgeSeconds).toString());
        }

        // 응답 body에는 AT만 반환
        RefreshTokenResponseDto safeResponse = RefreshTokenResponseDto.of(response.getAccessToken());
        return ResponseEntity.ok(ApiResponseDto.success(safeResponse));
    }

    /**
     * 비밀번호 찾기 요청 API
     */
    @PostMapping("/password/forgot")
    @Operation(summary = "비밀번호 찾기 요청", description = "이메일로 비밀번호 재설정 인증 코드를 발송합니다.")
    public ResponseEntity<ApiResponseDto<PasswordResetResponseDto>> requestPasswordReset(
            @RequestParam @Email(message = "올바른 이메일 형식이 아닙니다.") String email) {

        PasswordResetResponseDto response = authService.requestPasswordReset(email);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    /**
     * 비밀번호 재설정 API
     */
    @PostMapping("/password/reset")
    @Operation(summary = "비밀번호 재설정", description = "인증 코드와 새 비밀번호로 비밀번호를 재설정합니다.")
    public ResponseEntity<ApiResponseDto<Void>> resetPassword(
            @Valid @RequestBody PasswordResetRequest request) {

        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponseDto.successMsg("비밀번호가 재설정되었습니다"));
    }

    /**
     * 비밀번호 변경 API
     */
    @PutMapping("/password")
    @Operation(summary = "비밀번호 변경", description = "현재 비밀번호를 확인한 후 새 비밀번호로 변경합니다.")
    public ResponseEntity<ApiResponseDto<Void>> changePassword(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody PasswordChangeRequestDto request) {

        authService.changePassword(userDetails.getUser().getId(), request);
        return ResponseEntity.ok(ApiResponseDto.successMsg("비밀번호가 변경되었습니다"));
    }
}
