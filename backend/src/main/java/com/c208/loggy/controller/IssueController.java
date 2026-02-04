package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.service.DecisionStatusService;
import com.c208.loggy.service.IssueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/api/v1")
@Tag(name = "Issue", description = "안건 관리 API - 담당: 임찬혁")
public class IssueController {

    private final IssueService issueService;
    private final DecisionStatusService decisionStatusService;

    @Operation(summary = "결정문 조회 api", description = "issue id로 결정문을 조회합니다")
    @GetMapping("/issues/{issueId}/decision-record")
    public ResponseEntity<ApiResponseDto<?>> getDecisionRecord(
            @PathVariable Long issueId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        DecisionRecordResponseDto data = issueService.getDecisionRecord(issueId, userId);
        return ResponseEntity.ok(ApiResponseDto.success(data));
    }

    @Operation(summary = "안건 생성", description = "ISSUE-01")
    @PostMapping("/meetings/{meetingId}/issues")
    public ResponseEntity<ApiResponseDto<IssueResponse>> createIssue(
            @PathVariable Long meetingId,
            @RequestBody @Valid IssueCreateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success(issueService.create(meetingId, userId, request)));
    }

    @Operation(summary = "안건 목록 조회", description = "ISSUE-04")
    @GetMapping("/meetings/{meetingId}/issues")
    public ResponseEntity<ApiResponseDto<Map<String, List<IssueListResponse>>>> getIssues(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(
                Map.of("issues", issueService.findByMeetingId(meetingId, userId))));
    }

    @Operation(summary = "안건 상세 조회", description = "ISSUE-05")
    @GetMapping("/issues/{issueId}")
    public ResponseEntity<ApiResponseDto<IssueDetailResponse>> getIssue(
            @PathVariable Long issueId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(issueService.findById(issueId, userId)));
    }

    @Operation(summary = "하위 안건 생성", description = "ISSUE-03")
    @PostMapping("/issues/{issueId}/sub-issues")
    public ResponseEntity<ApiResponseDto<SubIssueResponse>> createSubIssue(
            @PathVariable Long issueId,
            @RequestBody @Valid SubIssueCreateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success(issueService.createSubIssue(issueId, userId, request)));
    }

    @Operation(summary = "안건 수정", description = "ISSUE-08 (Maintainer 전용)")
    @PutMapping("/issues/{issueId}")
    public ResponseEntity<ApiResponseDto<IssueDetailResponse>> updateIssue(
            @PathVariable Long issueId,
            @RequestBody @Valid IssueUpdateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(issueService.update(issueId, userId, request)));
    }

    @Operation(summary = "안건 재오픈", description = "ISSUE-07 (Maintainer 전용)")
    @PutMapping("/issues/{issueId}/reopen")
    public ResponseEntity<Void> reopenIssue(
            @PathVariable Long issueId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        issueService.reopen(issueId, userId);
        return ResponseEntity.ok().build();
    }

    @Operation(summary="결정문 생성여부조회 api",description = "결정문이 생성되었는지 여부를 조회하는 api입니다.(폴링용)")
    @GetMapping("/issues/{issueId}/decision-record/status")
    public ResponseEntity<ApiResponseDto<?>> getDecisionStatus(@PathVariable Long issueId){
        DecisionStatusResponse data = decisionStatusService.getStatusByIssueId(issueId);
        return ResponseEntity.ok(ApiResponseDto.success(data));
    }
}
