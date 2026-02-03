package com.c208.loggy.service;

import com.c208.loggy.dto.request.ProposalCreateRequest;
import com.c208.loggy.dto.response.ProposalDetailResponse;
import com.c208.loggy.dto.response.ProposalResponse;

public interface ProposalService {

    /** PR 생성 */
    ProposalResponse create(Long issueId, Long userId, ProposalCreateRequest request);

    /** PR 상세 조회 */
    ProposalDetailResponse findById(Long proposalId, Long userId);
}
