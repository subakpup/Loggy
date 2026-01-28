package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.BranchCreateRequest;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.repository.*;
import com.c208.loggy.repository.BranchChatStatsRepository.BranchCommitStats;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BranchServiceImpl implements BranchService {

    private final BranchRepository branchRepository;
    private final IssueRepository issueRepository;
    private final MeetingMemberRepository meetingMemberRepository;
    private final BranchChatStatsRepository branchChatStatsRepository;

    @Override
    @Transactional
    // 브랜치 생성: 안건 존재/회의 참여자 여부/중복 이름을 검증한다.
    public BranchResponse create(Long issueId, Long userId, BranchCreateRequest request) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));

        if (!meetingMemberRepository.existsByMeetingIdAndUserId(issue.getMeetingId(), userId)) {
            throw new CustomException(ErrorCode.MEETING_NOT_MEMBER);
        }

        if (branchRepository.existsByIssueIdAndName(issueId, request.getName())) {
            throw new CustomException(ErrorCode.BRANCH_NAME_DUPLICATE);
        }

        Branch branch = Branch.builder()
                .issueId(issueId)
                .createdBy(userId)
                .name(request.getName())
                .description(request.getDescription())
                .build();

        branchRepository.save(branch);
        return BranchResponse.from(branch);
    }

    @Override
    // 브랜치 목록 조회: 브랜치 리스트와 commitCount를 반환한다.
    public List<BranchListResponse> findByIssueId(Long issueId) {
        List<Branch> branches = branchRepository.findByIssueIdOrderByCreatedAtAsc(issueId);
        if (branches.isEmpty()) {
            return List.of();
        }

        List<Long> branchIds = branches.stream().map(Branch::getId).toList();
        Map<Long, BranchCommitStats> statsMap = branchChatStatsRepository.findCommitStatsByBranchIds(branchIds)
                .stream()
                .collect(Collectors.toMap(BranchCommitStats::branchId, s -> s));

        return branches.stream()
                .map(branch -> {
                    BranchCommitStats stats = statsMap.get(branch.getId());
                    long commitCount = stats != null ? stats.commitCount() : 0L;
                    return BranchListResponse.from(branch, (int) commitCount);
                })
                .collect(Collectors.toList());
    }

    @Override
    // 브랜치 상세 조회: 브랜치 정보와 commitCount를 반환한다.
    public BranchDetailResponse findById(Long branchId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));

        BranchCommitStats stats = branchChatStatsRepository.findCommitStatsByBranchIds(List.of(branchId))
                .stream()
                .findFirst()
                .orElse(null);
        long commitCount = stats != null ? stats.commitCount() : 0L;

        return BranchDetailResponse.builder()
                .id(branch.getId())
                .issueId(branch.getIssueId())
                .name(branch.getName())
                .description(branch.getDescription())
                .status(branch.getStatus().name())
                .createdBy(CreatorResponse.builder()
                        .id(branch.getCreatedBy())
                        .displayName("User" + branch.getCreatedBy())
                        .build())
                .createdAt(branch.getCreatedAt())
                .commitCount((int) commitCount)
                .build();
    }

    @Override
    // 브랜치 입장: 브랜치 존재 및 회의 참여자 여부를 검증한다.
    public void join(Long branchId, Long userId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));

        Issue issue = issueRepository.findById(branch.getIssueId())
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));

        if (!meetingMemberRepository.existsByMeetingIdAndUserId(issue.getMeetingId(), userId)) {
            throw new CustomException(ErrorCode.MEETING_NOT_MEMBER);
        }
    }

    @Override
    @Transactional
    // 브랜치 채택: 진행 중 브랜치를 ACCEPTED로 전환한다.
    public void accept(Long branchId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));

        if (!branch.isInProgress()) {
            throw new CustomException(ErrorCode.BRANCH_ALREADY_CLOSED);
        }

        branch.accept();
    }

    @Override
    @Transactional
    // 브랜치 기각: 진행 중 브랜치를 REJECTED로 전환한다.
    public void reject(Long branchId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));

        if (!branch.isInProgress()) {
            throw new CustomException(ErrorCode.BRANCH_ALREADY_CLOSED);
        }

        branch.reject();
    }
}
