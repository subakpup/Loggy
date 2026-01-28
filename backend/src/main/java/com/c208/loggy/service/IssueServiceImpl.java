package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.entity.DecisionRecord;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.repository.DecisionRecordRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class IssueServiceImpl implements IssueService {

    private final DecisionRecordRepository decisionRecordRepository;
    private final IssueRepository issueRepository;
    private final UserRepository userRepository;

    // DR-08: 결정문 조회 (타 담당자 구현 유지)
    @Override
    public DecisionRecordResponseDto getDecisionRecord(Long issueId) {


        //issue 가져오기
        Issue issue = issueRepository.findById(issueId).orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        DecisionRecord decisionRecord = decisionRecordRepository.findByIssueId(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_RECORD_NOT_FOUND));

        return DecisionRecordResponseDto.builder()
                .id(decisionRecord.getId())
                .issueName(issue.getIssueName())
                .routes(decisionRecord.getIssueRoute())
                .decider(userRepository.findById(issue.getMaintainer()).orElseThrow(()->new CustomException(ErrorCode.USER_NOT_FOUND)).getDisplayName())
                .decisionOpinion(decisionRecord.getAcceptedBranches())
                .decisionReason(decisionRecord.getReviewComment())
                .prReason(decisionRecord.getPrReason())
                .todos(decisionRecord.getTodos())
                .aiCommitSummary(decisionRecord.getAiCommitSummary())
                .createdAt(decisionRecord.getCreatedAt())
                .build();
    }

    // 안건 생성 (결정권자 미지정 시 생성자 자동 설정)
    @Override
    @Transactional
    public IssueResponse create(Long meetingId, Long userId, IssueCreateRequest request) {
        Long maintainerId = request.getMaintainerId() != null ? request.getMaintainerId() : userId;

        Issue issue = Issue.builder()
                .meetingId(meetingId)
                .createdBy(userId)
                .maintainer(maintainerId)
                .issueName(request.getName())
                .issueDetail(request.getDetail())
                .build();

        issueRepository.save(issue);
        return IssueResponse.from(issue);
    }

    // 회의별 최상위 안건을 조회하고 하위 안건을 트리로 구성
    @Override
    public List<IssueListResponse> findByMeetingId(Long meetingId) {
        List<Issue> rootIssues = issueRepository.findByMeetingIdAndParentIssueIsNullOrderByCreatedAtDesc(meetingId);

        return rootIssues.stream()
                .map(issue -> IssueListResponse.from(issue, 0, getSubIssuesRecursive(issue.getId())))
                .collect(Collectors.toList());

    }

    // 하위 안건 재귀 조회 (방식 B)
    private List<IssueListResponse> getSubIssuesRecursive(Long parentIssueId) {
        List<Issue> subIssues = issueRepository.findByParentIssueOrderByCreatedAtAsc(parentIssueId);
        return subIssues.stream()
                .map(sub -> IssueListResponse.from(sub, 0, getSubIssuesRecursive(sub.getId())))
                .collect(Collectors.toList());
    }

    // 안건 상세 조회 (하위 안건 포함)
    @Override
    public IssueDetailResponse findById(Long issueId) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));

        List<IssueListResponse> subIssues = getSubIssuesRecursive(issueId);

        return IssueDetailResponse.builder()
                .id(issue.getId())
                .name(issue.getIssueName())
                .detail(issue.getIssueDetail())
                .status(issue.getStatus().name())
                .parentIssueId(issue.getParentIssue())
                .maintainer(MaintainerResponse.builder()
                        .id(issue.getMaintainer())
                        .displayName("User" + issue.getMaintainer())
                        .build())
                .createdBy(MaintainerResponse.builder()
                        .id(issue.getCreatedBy())
                        .displayName("User" + issue.getCreatedBy())
                        .build())
                .createdAt(issue.getCreatedAt())
                .updatedAt(issue.getUpdatedAt())
                .closedAt(issue.getClosedAt())
                .subIssues(subIssues)
                .build();
    }

    // 하위 안건 생성 (상위 안건 결정권자 상속)
    @Override
    @Transactional
    public SubIssueResponse createSubIssue(Long issueId, Long userId, SubIssueCreateRequest request) {
        Issue parentIssue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_PARENT_NOT_FOUND));

        String detail = request.getDetail() != null ? request.getDetail() : "";

        Issue subIssue = Issue.builder()
                .meetingId(parentIssue.getMeetingId())
                .createdBy(userId)
                .maintainer(parentIssue.getMaintainer())
                .parentIssue(issueId)
                .issueName(request.getName())
                .issueDetail(detail)
                .build();

        issueRepository.save(subIssue);
        return SubIssueResponse.from(subIssue);
    }

    // 안건 수정 (maintainer 전용)
    @Override
    @Transactional
    public IssueDetailResponse update(Long issueId, Long userId, IssueUpdateRequest request) {
        Issue issue = getIssueWithMaintainerCheck(issueId, userId);

        String name = request.getName() != null ? request.getName() : issue.getIssueName();
        String detail = request.getDetail() != null ? request.getDetail() : issue.getIssueDetail();

        issue.update(name, detail);
        return findById(issueId);
    }

    // 안건 재오픈 (maintainer 전용, CLOSED 상태만 허용)
    @Override
    @Transactional
    public void reopen(Long issueId, Long userId) {
        Issue issue = getIssueWithMaintainerCheck(issueId, userId);

        if (!issue.isClosed()) {
            throw new CustomException(ErrorCode.ISSUE_NOT_CLOSED);
        }

        issue.reopen();
    }

    // maintainer 권한 체크
    private Issue getIssueWithMaintainerCheck(Long issueId, Long userId) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));

        if (!issue.getMaintainer().equals(userId)) {
            throw new CustomException(ErrorCode.ISSUE_NOT_MAINTAINER);
        }

        return issue;
    }
}
