package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.ProposalCreateRequest;
import com.c208.loggy.dto.response.ProposalDetailResponse;
import com.c208.loggy.dto.response.ProposalResponse;
import com.c208.loggy.entity.AcceptedBranch;
import com.c208.loggy.entity.Proposal;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class ProposalServiceImpl implements ProposalService {

    private final ProposalRepository proposalRepository;
    private final AcceptedBranchRepository acceptedBranchRepository;
    private final IssueRepository issueRepository;
    private final BranchRepository branchRepository;
    private final MeetingMemberRepository meetingMemberRepository;

    /**
     * PR 생성.
     * 1) 안건 조회 및 회의 멤버 검증
     * 2) 요청된 브랜치들이 해당 안건 소속인지 검증
     * 3) Proposal 저장
     * 4) accepted_branches 브릿지 테이블에 브랜치 매핑 저장
     */
    @Override
    @Transactional
    public ProposalResponse create(Long issueId, Long userId, ProposalCreateRequest request) {
        // 안건 조회 및 회의 멤버 검증
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        // 요청된 브랜치들이 해당 안건 소속인지 검증
        List<Branch> branches = branchRepository.findByIssueIdOrderByCreatedAtAsc(issueId);
        List<Long> validBranchIds = branches.stream().map(Branch::getId).toList();
        for (Long branchId : request.getBranches()) {
            if (!validBranchIds.contains(branchId)) {
                throw new CustomException(ErrorCode.PROPOSAL_INVALID_BRANCH);
            }
        }

        // PR 본문: prReason을 줄바꿈으로 합쳐서 저장
        String prContent = request.getPrReason() != null
                ? String.join("\n", request.getPrReason())
                : "";

        // Proposal 엔티티 생성 및 저장
        Proposal proposal = Proposal.builder()
                .issueId(issueId)
                .creatorId(userId)
                .title(issue.getIssueName())
                .prContent(prContent)
                .prReason(request.getPrReason())
                .build();
        proposalRepository.save(proposal);

        // accepted_branches 브릿지 테이블에 브랜치 매핑 저장
        List<AcceptedBranch> acceptedBranches = request.getBranches().stream()
                .map(branchId -> new AcceptedBranch(proposal.getId(), branchId))
                .toList();
        acceptedBranchRepository.saveAll(acceptedBranches);

        // PR 생성 시 안건 상태를 IN_REVIEW로 변경
        issue.toInReview();

        return ProposalResponse.from(proposal);
    }

    /**
     * PR 상세 조회.
     * Proposal 정보와 포함된 브랜치 ID 목록을 반환한다.
     */
    @Override
    public ProposalDetailResponse findById(Long proposalId, Long userId) {
        // PR 조회
        Proposal proposal = proposalRepository.findById(proposalId)
                .orElseThrow(() -> new CustomException(ErrorCode.PROPOSAL_NOT_FOUND));

        // 회의 멤버 검증
        Issue issue = issueRepository.findById(proposal.getIssueId())
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        // 포함된 브랜치 ID 목록 조회
        List<Long> branchIds = acceptedBranchRepository.findByPrId(proposalId).stream()
                .map(AcceptedBranch::getBranchId)
                .toList();

        // prReason 배열 → List 변환
        List<String> prReason = proposal.getPrReason() != null
                ? Arrays.asList(proposal.getPrReason())
                : List.of();

        return ProposalDetailResponse.builder()
                .id(proposal.getId())
                .branches(branchIds)
                .prReason(prReason)
                .build();
    }

    /**
     * 회의 멤버 여부를 검증한다.
     */
    private void validateMeetingMember(Long meetingId, Long userId) {
        if (!meetingMemberRepository.existsByMeetingIdAndUserId(meetingId, userId)) {
            throw new CustomException(ErrorCode.MEETING_NOT_MEMBER);
        }
    }
}
