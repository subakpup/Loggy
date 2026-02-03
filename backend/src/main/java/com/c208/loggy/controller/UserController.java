package com.c208.loggy.controller;

import com.c208.loggy.config.util.SecurityUtil;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.UserProfileUpdateRequest;
import com.c208.loggy.dto.request.UserStatusChangeRequestDto;
import com.c208.loggy.dto.response.CursorResponse;
import com.c208.loggy.dto.response.UserProfileResponse;
import com.c208.loggy.dto.response.UserSearchResponse;
import com.c208.loggy.dto.response.UserStatusResponseDto;
import com.c208.loggy.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 사용자 관련 REST 컨트롤러
 * 사용자 검색, 프로필 조회/수정, 상태 변경 기능을 제공한다.
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "User", description = "사용자 API")
public class UserController {

    private final UserService userService;
    private final SecurityUtil securityUtil;

    /**
     * 커서 기반 사용자 검색
     * 이메일 또는 닉네임(displayName)에 키워드가 포함된 사용자를 검색한다.
     * size + 1개를 조회하여 다음 페이지 존재 여부(hasNext)를 판단하는 커서 기반 페이징을 사용한다.
     *
     * @param q      검색 키워드 (이메일 또는 닉네임에 포함된 문자열)
     * @param lastId 이전 페이지의 마지막 사용자 ID (첫 페이지는 0)
     * @param size   한 페이지당 조회할 사용자 수 (기본값 20)
     */
    @GetMapping("/search")
    @Operation(summary = "사용자 검색", description = "이메일 또는 닉네임으로 사용자를 검색합니다.")
    public ResponseEntity<ApiResponseDto<CursorResponse<UserSearchResponse>>> searchUsers(
            @RequestParam String q,
            @RequestParam(required = false, defaultValue = "0") Long lastId,
            @RequestParam(defaultValue = "20") int size) {
        CursorResponse<UserSearchResponse> response = userService.searchUsers(q, lastId, size);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    /**
     * 내 프로필 조회 API
     * - JWT 인증된 사용자의 프로필 정보(id, email, displayName, status)를 반환
     */
    @GetMapping("/me")
    @Operation(summary = "내 프로필 조회", description = "현재 로그인한 사용자의 프로필 정보를 조회합니다.")
    public ResponseEntity<ApiResponseDto<UserProfileResponse>> getMyProfile() {
        Long userId = securityUtil.getCurrentUserIdOrThrow();
        UserProfileResponse response = userService.getMyProfile(userId);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    /**
     * 특정 사용자 프로필 조회 API
     */
    @GetMapping("/{userId}")
    @Operation(summary = "사용자 프로필 조회", description = "특정 사용자의 프로필 정보를 조회합니다.")
    public ResponseEntity<ApiResponseDto<UserProfileResponse>> getUserProfile(
            @PathVariable Long userId) {
        UserProfileResponse response = userService.getMyProfile(userId);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    /**
     * 프로필 수정 API
     * - displayName 변경 (최대 80자, 빈 값 불가)
     */
    @PutMapping("/me")
    @Operation(summary = "프로필 수정", description = "사용자의 프로필 정보를 수정합니다.")
    public ResponseEntity<ApiResponseDto<UserProfileResponse>> updateMyProfile(
            @Valid @RequestBody UserProfileUpdateRequest request) {
        Long userId = securityUtil.getCurrentUserIdOrThrow();
        UserProfileResponse response = userService.updateMyProfile(userId, request);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }

    /**
     * 사용자 상태 변경 API
     * - AuthController POST /auth/status 에서 이동됨 (리팩토링)
     * - 사용자가 직접 상태를 변경 (ONLINE/OFFLINE/MEETING/EMPTY)
     * - 로그인/로그아웃 시 자동 상태 변경(goOnline/goOffline)은 AuthService에서 처리
     */
    @PutMapping("/me/status")
    @Operation(summary = "상태 변경", description = "사용자 상태를 변경합니다. (ONLINE/OFFLINE/MEETING/EMPTY)")
    public ResponseEntity<ApiResponseDto<UserStatusResponseDto>> changeStatus(
            @Valid @RequestBody UserStatusChangeRequestDto request) {
        Long userId = securityUtil.getCurrentUserIdOrThrow();
        UserStatusResponseDto response = userService.changeStatus(userId, request);
        return ResponseEntity.ok(ApiResponseDto.success(response));
    }
}
