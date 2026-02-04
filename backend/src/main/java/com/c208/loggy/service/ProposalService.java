package com.c208.loggy.service;

import com.c208.loggy.dto.request.ProposalCreateRequest;
import com.c208.loggy.dto.request.ProposalReviewRequest;
import com.c208.loggy.dto.response.ProposalDetailResponse;
import com.c208.loggy.dto.response.ProposalResponse;
import com.c208.loggy.dto.response.ProposalReviewResponse;

public interface ProposalService {

    /** PR 생성 */
    ProposalResponse create(Long issueId, Long userId, ProposalCreateRequest request);

    /** PR 상세 조회 */
    ProposalDetailResponse findById(Long proposalId, Long userId);

    /** PR 검토 */
    ProposalReviewResponse reviewProposal(ProposalReviewRequest request, Long proposalId, Long userId);
}
