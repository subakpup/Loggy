package com.c208.loggy.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * PR 생성 요청 DTO.
 * API Spec: POST /api/v1/issues/{issueId}/proposals
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProposalCreateRequest {

    /** 채택할 브랜치 ID 목록 */
    @NotEmpty(message = "브랜치를 1개 이상 선택해야 합니다")
    private List<Long> branches;

    /** PR 근거 목록 */
    private List<String> prReason;
}
