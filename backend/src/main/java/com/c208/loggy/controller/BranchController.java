package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.BranchCreateRequest;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.service.BranchService;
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
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@Tag(name = "Branch", description = "브랜치 관리 API - 담당: 임찬혁")
public class BranchController {

    private final BranchService branchService;

    /**
     * 브랜치 생성: 안건 기준으로 브랜치를 생성한다.
     */
    @PostMapping("/issues/{issueId}/branches")
    @Operation(summary = "브랜치 생성", description = "BRANCH-01")
    public ResponseEntity<ApiResponseDto<BranchResponse>> createBranch(
            @PathVariable Long issueId,
            @RequestBody @Valid BranchCreateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDto.success(branchService.create(issueId, userId, request)));
    }

    /**
     * 브랜치 목록 조회: 안건 내 브랜치 리스트를 반환한다.
     */
    @GetMapping("/issues/{issueId}/branches")
    @Operation(summary = "브랜치 목록 조회", description = "BRANCH-02")
    public ResponseEntity<ApiResponseDto<Map<String, List<BranchListResponse>>>> getBranches(
            @PathVariable Long issueId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(
                ApiResponseDto.success(Map.of("branches", branchService.findByIssueId(issueId, userId))));
    }

    /**
     * 브랜치 상세 조회: 브랜치 정보와 커밋 수를 반환한다.
     */
    @GetMapping("/branches/{branchId}")
    @Operation(summary = "브랜치 상세 조회", description = "BRANCH-03")
    public ResponseEntity<ApiResponseDto<BranchDetailResponse>> getBranch(
            @PathVariable Long branchId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(branchService.findById(branchId, userId)));
    }

    /**
     * 브랜치 입장: 브랜치 접근 권한을 검증한다.
     */
    @PostMapping("/branches/{branchId}/join")
    @Operation(summary = "브랜치 입장", description = "BRANCH-05")
    public ResponseEntity<ApiResponseDto<Map<String, String>>> joinBranch(
            @PathVariable Long branchId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        branchService.join(branchId, userId);
        return ResponseEntity.ok(ApiResponseDto.success(Map.of("message", "브랜치에 입장했습니다")));
    }
}
