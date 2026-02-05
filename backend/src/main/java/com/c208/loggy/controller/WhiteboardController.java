package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.response.WhiteboardResponse;
import com.c208.loggy.service.WhiteboardService;
import com.c208.loggy.type.ChatScopeType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 화이트보드 REST API 컨트롤러
 * Issue/Branch 단위로 화이트보드 세션 관리
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/whiteboard/{scopeType}/{scopeId}")
@Tag(name = "Whiteboard", description = "화이트보드 관리 API")
public class WhiteboardController {

    private final WhiteboardService whiteboardService;

    /**
     * 화이트보드 세션 생성
     */
    @PostMapping("/create")
    @Operation(summary = "화이트보드 세션 생성", description = "Issue 또는 Branch에 화이트보드 세션을 시작합니다.")
    public ResponseEntity<ApiResponseDto<Map<String, String>>> createWhiteboard(
            @PathVariable String scopeType,
            @PathVariable Long scopeId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        ChatScopeType type = ChatScopeType.valueOf(scopeType.toUpperCase());
        whiteboardService.create(type, scopeId, userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success(Map.of("message", "화이트보드가 생성되었습니다.")));
    }

    /**
     * 화이트보드 상태 조회
     */
    @GetMapping
    @Operation(summary = "화이트보드 상태 조회", description = "현재 화이트보드의 상태(참여자 목록 등)를 조회합니다.")
    public ResponseEntity<ApiResponseDto<WhiteboardResponse>> getWhiteboard(
            @PathVariable String scopeType,
            @PathVariable Long scopeId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        ChatScopeType type = ChatScopeType.valueOf(scopeType.toUpperCase());
        return ResponseEntity.ok(ApiResponseDto.success(whiteboardService.getWhiteboard(type, scopeId, userId)));
    }

    /**
     * 화이트보드 세션 종료
     */
    @DeleteMapping
    @Operation(summary = "화이트보드 세션 종료", description = "화이트보드 세션을 종료하고 데이터를 삭제합니다.")
    public ResponseEntity<ApiResponseDto<Map<String, String>>> deleteWhiteboard(
            @PathVariable String scopeType,
            @PathVariable Long scopeId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        ChatScopeType type = ChatScopeType.valueOf(scopeType.toUpperCase());
        whiteboardService.delete(type, scopeId, userId);
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("message", "화이트보드가 종료되었습니다.")));
    }

    /**
     * 화이트보드 입장
     */
    @PostMapping("/join")
    @Operation(summary = "화이트보드 입장", description = "화이트보드 세션에 참여합니다.")
    public ResponseEntity<ApiResponseDto<Map<String, String>>> joinWhiteboard(
            @PathVariable String scopeType,
            @PathVariable Long scopeId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        ChatScopeType type = ChatScopeType.valueOf(scopeType.toUpperCase());
        whiteboardService.join(type, scopeId, userId);
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("message", "화이트보드에 입장했습니다.")));
    }

    /**
     * 화이트보드 퇴장
     */
    @PostMapping("/leave")
    @Operation(summary = "화이트보드 퇴장", description = "화이트보드 세션에서 나갑니다.")
    public ResponseEntity<ApiResponseDto<Map<String, String>>> leaveWhiteboard(
            @PathVariable String scopeType,
            @PathVariable Long scopeId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        ChatScopeType type = ChatScopeType.valueOf(scopeType.toUpperCase());
        whiteboardService.leave(type, scopeId, userId);
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("message", "화이트보드에서 퇴장했습니다.")));
    }
}
