package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.MeetingCreateRequest;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.service.MeetingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Meeting", description = "회의 관리 API - 담당: 임찬혁")
public class MeetingController {

    private final MeetingService meetingService;

    /**
     * 회의 생성 API: 팀 기준으로 회의와 멤버를 생성한다.
     */
    @PostMapping("/teams/{teamId}/meetings")
    @Operation(summary = "회의 생성", description = "MEET-01")
    public ResponseEntity<ApiResponseDto<MeetingResponse>> createMeeting(
            @PathVariable Long teamId,
            @RequestBody @Valid MeetingCreateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success(meetingService.create(teamId, userId, request)));
    }

    /**
     * 회의 목록 조회 API: 팀에 속한 회의를 최신순으로 반환한다.
     */
    @GetMapping("/teams/{teamId}/meetings")
    @Operation(summary = "회의 목록 조회", description = "MEET-03")
    public ResponseEntity<ApiResponseDto<Map<String, List<MeetingListResponse>>>> getMeetings(
            @PathVariable Long teamId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(
                Map.of("meetings", meetingService.findByTeamId(teamId, userId))));
    }

    /**
     * 회의 상세 조회 API: 회의 정보와 참여자 목록을 반환한다.
     */
    @GetMapping("/meetings/{meetingId}")
    @Operation(summary = "회의 상세 조회", description = "MEET-04")
    public ResponseEntity<ApiResponseDto<MeetingDetailResponse>> getMeeting(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(meetingService.findById(meetingId, userId)));
    }

    /**
     * 회의 입장 API: 사용자가 해당 회의에 속해있는지 확인한다.
     */
    @PostMapping("/meetings/{meetingId}/join")
    @Operation(summary = "회의 입장", description = "MEET-05")
    public ResponseEntity<ApiResponseDto<Map<String, String>>> joinMeeting(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        meetingService.join(meetingId, userId);
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("message", "회의에 입장했습니다")));
    }

    /**
     * 회의 시작 API: Owner 권한으로 회의를 시작 상태로 전환한다.
     */
    @PutMapping("/meetings/{meetingId}/start")
    @Operation(summary = "회의 시작", description = "MEET-06 (Owner 전용)")
    public ResponseEntity<Void> startMeeting(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        meetingService.start(meetingId, userId);
        return ResponseEntity.ok().build();
    }

    /**
     * 회의 종료 API: Owner 권한으로 회의를 종료 상태로 전환한다.
     */
    @PutMapping("/meetings/{meetingId}/end")
    @Operation(summary = "회의 종료", description = "MEET-07 (Owner 전용)")
    public ResponseEntity<ApiResponseDto<MeetingResponse>> endMeeting(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(meetingService.end(meetingId, userId)));
    }

    /**
     * 진행 중 현황 API: 회의 내 이슈 현황을 요약한다.
     */
    @GetMapping("/meetings/{meetingId}/status")
    @Operation(summary = "진행 중 현황", description = "MEET-08")
    public ResponseEntity<ApiResponseDto<MeetingStatusResponse>> getMeetingStatus(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(meetingService.getStatus(meetingId, userId)));
    }

    /**
     * 참여자 목록 API: 회의 참여자 정보를 반환한다.
     */
    @GetMapping("/meetings/{meetingId}/members")
    @Operation(summary = "참여자 목록")
    public ResponseEntity<ApiResponseDto<Map<String, List<MeetingMemberResponse>>>> getMembers(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(
                Map.of("members", meetingService.getMembers(meetingId, userId))));
    }
}
