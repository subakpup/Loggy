package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.response.BranchHistoryResponse;
import com.c208.loggy.dto.response.GitGraphResponse;
import com.c208.loggy.dto.response.IssueHistoryResponse;
import com.c208.loggy.entity.MeetingRecords;
import com.c208.loggy.service.HistoryService;
import com.c208.loggy.service.MeetingRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/history")
@Tag(name="History", description = "히스토리 API")
public class HistoryController {

    private final HistoryService historyService;
    private final MeetingRecordService meetingRecordService;
    //Git Graph 조회 api
    @Operation(summary = "Git Graph 조회 api",description = "회의 흐름 트리 구조 조회")
    @GetMapping("/git-graph/{meetingId}")
    public ResponseEntity<ApiResponseDto<?>> getGitGraph(@PathVariable Long meetingId, @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        GitGraphResponse data = historyService.getGitGraph(meetingId,userId);
        return ResponseEntity.ok(ApiResponseDto.success(data));
    }

    //회의 상세조회 api
    @Operation(summary = "회의 상세조회 api",description = "회의 클릭시 나오는 회의록 조회")
    @GetMapping("/meeting-detail/{meetingId}")
    public ResponseEntity<ApiResponseDto<?>> getMeetingDetails(@PathVariable Long meetingId, @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        MeetingRecords data = meetingRecordService.getMeetingRecords(meetingId,userId);
        return ResponseEntity.ok(ApiResponseDto.success(data));

    }
    //이슈 상세 조회 api
    @Operation(summary = "이슈 상세조회 api",description = "이슈 클릭시 나오는 결정문과 커밋채팅 조회")
    @GetMapping("/issue-detail/{issueId}")
    public ResponseEntity<ApiResponseDto<?>> getIssueDetails(@PathVariable Long issueId,@AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        IssueHistoryResponse data = historyService.getIssueHistory(issueId,userId);
        return ResponseEntity.ok(ApiResponseDto.success(data));

    }
    //브랜치 상세 조회 api
    @Operation(summary = "브랜치 상세조회 api", description = "브랜치 클릭 시 나오는 커밋채팅 조회")
    @GetMapping("/branch-detail/{branchId}")
    public ResponseEntity<ApiResponseDto<?>> getBranchDetails(@PathVariable Long branchId,@AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        BranchHistoryResponse data = historyService.getBranchHistory(branchId,userId);
        return ResponseEntity.ok(ApiResponseDto.success(data));

    }
}
