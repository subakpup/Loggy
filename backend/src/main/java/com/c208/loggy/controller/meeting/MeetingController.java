package com.c208.loggy.controller.meeting;

import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.meeting.request.MeetingCreateRequest;
import com.c208.loggy.dto.meeting.response.*;
import com.c208.loggy.service.meeting.MeetingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Meeting", description = "회의 관리 API - 담당: 임찬혁")
public class MeetingController {

    private final MeetingService meetingService;

    private Long getCurrentUserId() {
        return 1L; // TODO: Security Context에서 추출
    }

    @PostMapping("/teams/{teamId}/meetings")
    @Operation(summary = "회의 생성", description = "MEET-01")
    public ResponseEntity<ApiResponseDto<MeetingResponse>> createMeeting(
            @PathVariable Long teamId,
            @RequestBody @Valid MeetingCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success(meetingService.create(teamId, getCurrentUserId(), request)));
    }

    @GetMapping("/teams/{teamId}/meetings")
    @Operation(summary = "회의 목록 조회", description = "MEET-03")
    public ResponseEntity<ApiResponseDto<Map<String, List<MeetingListResponse>>>> getMeetings(
            @PathVariable Long teamId) {
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("meetings", meetingService.findByTeamId(teamId))));
    }

    @GetMapping("/meetings/{meetingId}")
    @Operation(summary = "회의 상세 조회", description = "MEET-04")
    public ResponseEntity<ApiResponseDto<MeetingDetailResponse>> getMeeting(@PathVariable Long meetingId) {
        return ResponseEntity.ok(ApiResponseDto.success(meetingService.findById(meetingId)));
    }

    @PostMapping("/meetings/{meetingId}/join")
    @Operation(summary = "회의 입장", description = "MEET-05")
    public ResponseEntity<ApiResponseDto<Map<String, String>>> joinMeeting(@PathVariable Long meetingId) {
        meetingService.join(meetingId, getCurrentUserId());
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("message", "회의에 입장했습니다")));
    }

    @PutMapping("/meetings/{meetingId}/start")
    @Operation(summary = "회의 시작", description = "MEET-06 (Owner 전용)")
    public ResponseEntity<Void> startMeeting(@PathVariable Long meetingId) {
        meetingService.start(meetingId, getCurrentUserId());
        return ResponseEntity.ok().build();
    }

    @PutMapping("/meetings/{meetingId}/end")
    @Operation(summary = "회의 종료", description = "MEET-07 (Owner 전용)")
    public ResponseEntity<ApiResponseDto<MeetingResponse>> endMeeting(@PathVariable Long meetingId) {
        return ResponseEntity.ok(ApiResponseDto.success(meetingService.end(meetingId, getCurrentUserId())));
    }

    @GetMapping("/meetings/{meetingId}/status")
    @Operation(summary = "진행 중 현황", description = "MEET-08")
    public ResponseEntity<ApiResponseDto<MeetingStatusResponse>> getMeetingStatus(@PathVariable Long meetingId) {
        return ResponseEntity.ok(ApiResponseDto.success(meetingService.getStatus(meetingId)));
    }

    @GetMapping("/meetings/{meetingId}/members")
    @Operation(summary = "참여자 목록")
    public ResponseEntity<ApiResponseDto<Map<String, List<MeetingMemberResponse>>>> getMembers(@PathVariable Long meetingId) {
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("members", meetingService.getMembers(meetingId))));
    }
}
