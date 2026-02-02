package com.c208.loggy.controller;

import com.c208.loggy.config.security.auth.CustomUserDetails;
import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.response.GitGraphResponse;
import com.c208.loggy.service.HistoryService;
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
    //Git Graph 조회 api
    @Operation(summary = "Git Graph 조회 api",description = "회의 흐름 트리 구조 조회")
    @GetMapping("/git-graph/{meetingId}")
    public ResponseEntity<ApiResponseDto<?>> getGitGraph(@PathVariable Long meetingId, @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails.getUser().getId();
        GitGraphResponse data = historyService.getGitGraph(meetingId,userId);
        return ResponseEntity.ok(ApiResponseDto.success(data));
    }


}
