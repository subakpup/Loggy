package com.c208.loggy.controller;

import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.response.DecisionRecordResponseDto;
import com.c208.loggy.service.IssueService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/api/v1/issues")
public class IssueController {

    private final IssueService issueService;

    @Operation(
            summary = "결정문 조회 api",
            description = "issue id로 결정문을 조회합니다"
            //TODO:나중에 인증 필요하다고 명시 필요
    )
    @GetMapping("/{issueId}/decision-record")
    public ResponseEntity<ApiResponseDto<?>> getDecisionRecord(@PathVariable Long issueId){

        DecisionRecordResponseDto data = issueService.getDecisionRecord(issueId);
        return ResponseEntity.ok(ApiResponseDto.success(data));
    }

}
