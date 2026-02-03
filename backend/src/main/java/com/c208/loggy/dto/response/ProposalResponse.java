package com.c208.loggy.dto.response;

import com.c208.loggy.entity.Proposal;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * PR 생성 응답 DTO.
 * API Spec: { id, status("open"), createdAt }
 */
@Getter
@Builder
public class ProposalResponse {
    private Long id;
    private String status;
    private LocalDateTime createdAt;

    /** PR 생성 직후에는 항상 "open" 상태 */
    public static ProposalResponse from(Proposal proposal) {
        return ProposalResponse.builder()
                .id(proposal.getId())
                .status("open")
                .createdAt(proposal.getCreatedAt())
                .build();
    }
}
