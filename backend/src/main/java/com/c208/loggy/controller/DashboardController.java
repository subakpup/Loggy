package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.response.DashboardSummaryResponse;
import com.c208.loggy.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "메인 대시보드 요약 API")
public class DashboardController {

    private final DashboardService dashboardService;

    /**
     * 메인 대시보드 요약 (오픈 안건/검토 대기)
     */
    @GetMapping("/summary")
    @Operation(summary = "대시보드 요약", description = "참가 중 회의의 OPEN 안건 수 + 나에게 온 PR 대기 수")
    public ResponseEntity<ApiResponseDto<DashboardSummaryResponse>> getSummary(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(ApiResponseDto.success(dashboardService.getSummary(userId)));
    }
}
