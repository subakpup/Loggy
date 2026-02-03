package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.DmCreateRequest;
import com.c208.loggy.dto.response.DmMessageResponse;
import com.c208.loggy.dto.response.DmSessionResponse;
import com.c208.loggy.entity.dm.DmSession;
import com.c208.loggy.service.DmService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * DM REST API 컨트롤러
 * - 세션 생성/조회, 메시지 조회, 읽음 처리
 */
@RestController
@RequestMapping("/api/v1/dm")
@RequiredArgsConstructor
@Tag(name = "DM", description = "다이렉트 메시지 API")
public class DmController {

	private final DmService dmService;

	/**
	 * DM 세션 생성/조회
	 * POST /api/v1/dm
	 * - 상대방과 기존 세션이 있으면 반환, 없으면 새로 생성
	 */
	@PostMapping
	@Operation(summary = "DM 세션 생성/조회", description = "상대방과의 DM 세션을 생성하거나 기존 세션을 반환합니다")
	public ResponseEntity<ApiResponseDto<Map<String, Long>>> createOrGetSession(
		@RequestBody DmCreateRequest request,
		@AuthenticationPrincipal CustomUserDetails userDetails) {
		Long userId = userDetails.getUser().getId();
		DmSession session = dmService.createOrGetSession(userId, request.getTargetUserId());
		return ResponseEntity.ok(ApiResponseDto.success(Map.of("sessionId", session.getId())));
	}

	/**
	 * 내 DM 세션 목록 조회
	 * GET /api/v1/dm
	 */
	@GetMapping
	@Operation(summary = "DM 세션 목록 조회", description = "내가 참여한 DM 대화방 리스트를 최신 메시지순으로 반환합니다")
	public ResponseEntity<ApiResponseDto<Map<String, List<DmSessionResponse>>>> getSessionList(
		@AuthenticationPrincipal CustomUserDetails userDetails) {
		Long userId = userDetails.getUser().getId();
		List<DmSessionResponse> sessions = dmService.getSessionList(userId);
		return ResponseEntity.ok(ApiResponseDto.success(Map.of("sessions", sessions)));
	}

	/**
	 * DM 메시지 조회 (커서 기반 페이징)
	 * GET /api/v1/dm/{sessionId}/messages?lastSeq=0&limit=50
	 */
	@GetMapping("/{sessionId}/messages")
	@Operation(summary = "DM 메시지 조회", description = "lastSeq 이후 메시지를 limit개 조회합니다")
	public ResponseEntity<ApiResponseDto<Map<String, List<DmMessageResponse>>>> getMessages(
		@PathVariable Long sessionId,
		@RequestParam(required = false, defaultValue = "0") Integer lastSeq,
		@RequestParam(required = false) Integer beforeSeq,
		@RequestParam(defaultValue = "50") int limit,
		@AuthenticationPrincipal CustomUserDetails userDetails) {
		Long userId = userDetails.getUser().getId();
		List<DmMessageResponse> messages = dmService.getMessages(sessionId, lastSeq, beforeSeq, limit, userId);
		return ResponseEntity.ok(ApiResponseDto.success(Map.of("messages", messages)));
	}

	/**
	 * DM 읽음 처리
	 * PUT /api/v1/dm/{sessionId}/read
	 * - DM창 진입 시 호출하여 마지막 메시지까지 읽음 처리
	 */
	@PutMapping("/{sessionId}/read")
	@Operation(summary = "DM 읽음 처리", description = "DM창 진입 시 호출하여 읽음 위치를 업데이트합니다")
	public ResponseEntity<ApiResponseDto<String>> markAsRead(
		@PathVariable Long sessionId,
		@AuthenticationPrincipal CustomUserDetails userDetails) {
		Long userId = userDetails.getUser().getId();
		dmService.markAsRead(sessionId, userId);
		return ResponseEntity.ok(ApiResponseDto.success("읽음 처리되었습니다"));
	}
	/**
	 * DM 세션 나가기
	 * DELETE /api/v1/dm/{sessionId}
	 */
	@DeleteMapping("/{sessionId}")
	@Operation(summary = "DM 세션 나가기", description = "대화방을 나갑니다. 상대방에게는 영향을 주지 않으며, 재입장 시 대화 내용이 복구됩니다.")
	public ResponseEntity<ApiResponseDto<String>> leaveSession(
		@PathVariable Long sessionId,
		@AuthenticationPrincipal CustomUserDetails userDetails) {
		Long userId = userDetails.getUser().getId();
		dmService.leaveSession(sessionId, userId);
		return ResponseEntity.ok(ApiResponseDto.success("대화방을 나갔습니다"));
	}
}
