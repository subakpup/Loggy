package com.c208.loggy.controller;

import com.c208.loggy.config.util.SecurityUtil;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.FriendRequestCreateDto;
import com.c208.loggy.dto.request.FriendRequestRespondDto;
import com.c208.loggy.dto.response.FriendListResponse;
import com.c208.loggy.dto.response.FriendRequestResponse;
import com.c208.loggy.service.FriendService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 친구 관리 REST 컨트롤러
 * 친구 요청 전송/응답/취소, 요청 목록 조회, 친구 목록 조회/삭제 엔드포인트를 제공한다.
 * 모든 API는 JWT 인증된 사용자의 ID를 SecurityUtil에서 추출하여 사용한다.
 */
@RestController
@RequestMapping("/api/v1/friends")
@RequiredArgsConstructor
@Tag(name = "Friend", description = "친구 관리 API")
public class FriendController {

    private final FriendService friendService;
    private final SecurityUtil securityUtil;

    /** SecurityContext에서 현재 로그인한 사용자 ID를 가져오는 헬퍼 메서드 */
    private Long getCurrentUserId() {
        return securityUtil.getCurrentUserIdOrThrow();
    }

    /**
     * 친구 요청 전송
     * 상대방이 이미 나에게 PENDING 요청을 보낸 상태면 자동 수락되어 즉시 친구가 된다.
     */
    @PostMapping("/requests")
    @Operation(summary = "친구 요청")
    public ResponseEntity<ApiResponseDto<FriendRequestResponse>> sendFriendRequest(
            @RequestBody @Valid FriendRequestCreateDto request) {
        FriendRequestResponse response = friendService.sendRequest(getCurrentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponseDto.success(response));
    }

    /**
     * 받은 친구 요청에 대해 수락 또는 거절
     * @param senderId 요청을 보낸 사용자의 ID (URL 경로에서 전달)
     */
    @PutMapping("/requests/{senderId}")
    @Operation(summary = "친구 요청 응답 (수락/거절)")
    public ResponseEntity<ApiResponseDto<Void>> respondFriendRequest(
            @PathVariable Long senderId,
            @RequestBody @Valid FriendRequestRespondDto request) {
        friendService.respondRequest(getCurrentUserId(), senderId, request);
        String message = request.getAccept() ? "친구 요청을 수락했습니다." : "친구 요청을 거절했습니다.";
        return ResponseEntity.ok(ApiResponseDto.successMsg(message));
    }

    /**
     * 내가 보낸 친구 요청 취소
     * @param receiverId 요청을 받은 사용자의 ID (URL 경로에서 전달)
     */
    @DeleteMapping("/requests/{receiverId}")
    @Operation(summary = "친구 요청 취소")
    public ResponseEntity<ApiResponseDto<Void>> cancelFriendRequest(
            @PathVariable Long receiverId) {
        friendService.cancelRequest(getCurrentUserId(), receiverId);
        return ResponseEntity.ok(ApiResponseDto.successMsg("친구 요청이 취소되었습니다."));
    }

    /** 내가 받은 PENDING 상태의 친구 요청 목록 조회 */
    @GetMapping("/requests/received")
    @Operation(summary = "받은 친구 요청 목록")
    public ResponseEntity<ApiResponseDto<Map<String, List<FriendRequestResponse>>>> getReceivedRequests() {
        List<FriendRequestResponse> response = friendService.getReceivedRequests(getCurrentUserId());
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("requests", response)));
    }

    /** 내가 보낸 PENDING 상태의 친구 요청 목록 조회 */
    @GetMapping("/requests/sent")
    @Operation(summary = "보낸 친구 요청 목록")
    public ResponseEntity<ApiResponseDto<Map<String, List<FriendRequestResponse>>>> getSentRequests() {
        List<FriendRequestResponse> response = friendService.getSentRequests(getCurrentUserId());
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("requests", response)));
    }

    /** 현재 사용자의 친구 목록 조회 */
    @GetMapping
    @Operation(summary = "친구 목록 조회")
    public ResponseEntity<ApiResponseDto<Map<String, List<FriendListResponse>>>> getFriends() {
        List<FriendListResponse> response = friendService.getFriends(getCurrentUserId());
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("friends", response)));
    }

    /**
     * 친구 삭제 (양방향 친구 관계 해제)
     * @param friendId 삭제할 친구의 사용자 ID
     */
    @DeleteMapping("/{friendId}")
    @Operation(summary = "친구 삭제")
    public ResponseEntity<ApiResponseDto<Void>> deleteFriend(
            @PathVariable Long friendId) {
        friendService.deleteFriend(getCurrentUserId(), friendId);
        return ResponseEntity.ok(ApiResponseDto.successMsg("친구가 삭제되었습니다."));
    }
}
