package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.ProposalCreateRequest;
import com.c208.loggy.dto.request.ProposalReviewRequest;
import com.c208.loggy.dto.response.ProposalDetailResponse;
import com.c208.loggy.dto.response.ProposalResponse;
import com.c208.loggy.dto.response.ProposalReviewResponse;

import java.util.List;
import com.c208.loggy.service.ProposalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@Tag(name = "Proposal", description = "PR(결정 제안) 관리 API")
public class ProposalController {

    private final ProposalService proposalService;

    /**
     * PR 생성 — 브랜치를 선택하고 근거를 작성하여 결정을 제안한다.
     */
    @PostMapping("/issues/{issueId}/proposals")
    @Operation(summary = "PR 생성", description = "브랜치의 결정 제안 생성")
    public ResponseEntity<ApiResponseDto<ProposalResponse>> createProposal(
            @PathVariable Long issueId,
            @RequestBody @Valid ProposalCreateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success(proposalService.create(issueId, userId, request)));
    }

    /**
     * PR 상세 조회 — PR 내용 및 포함된 브랜치, 근거를 조회한다.
     */
    @GetMapping("/proposals/{proposalId}")
    @Operation(summary = "PR 상세 조회", description = "PR 요청 내용 조회")
    public ResponseEntity<ApiResponseDto<ProposalDetailResponse>> getProposal(
            @PathVariable Long proposalId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(
                ApiResponseDto.success(proposalService.findById(proposalId, userId)));
    }

    /**
     * PR 검토
     */
    @PostMapping("/proposals/{proposalId}/decision-record")
    @Operation(summary = "PR 검토 api", description = "결정권자의 pr 검토(승인/거절)")
    public ResponseEntity<ApiResponseDto<?>> reviewProposal(@PathVariable Long proposalId, @RequestBody ProposalReviewRequest request , @AuthenticationPrincipal CustomUserDetails userDetails){
        Long userId = userDetails.getUser().getId();
        ProposalReviewResponse data = proposalService.reviewProposal(request,proposalId,userId);
        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(ApiResponseDto.success(data,"pr이 review되었습니다."));

    }

    /**
     * Issue의 PR 목록 조회
     */
    @GetMapping("/issues/{issueId}/proposals")
    @Operation(summary = "Issue의 PR 목록 조회", description = "안건에 속한 PR 목록을 조회합니다")
    public ResponseEntity<ApiResponseDto<List<ProposalResponse>>> getProposalsByIssue(
            @PathVariable Long issueId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(
                ApiResponseDto.success(proposalService.getProposalsByIssueId(issueId, userId)));
    }
}
