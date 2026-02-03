package com.c208.loggy.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * PR 상세 조회 응답 DTO.
 * API Spec: { id, branches: [1,2], prReason: ["...", "..."] }
 */
@Getter
@Builder
public class ProposalDetailResponse {
    private Long id;
    private List<Long> branches;
    private List<String> prReason;
}
