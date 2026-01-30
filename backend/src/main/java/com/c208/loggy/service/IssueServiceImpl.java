package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.entity.DecisionRecord;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.repository.DecisionRecordRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingMemberRepository;
import com.c208.loggy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class IssueServiceImpl implements IssueService {

    private final DecisionRecordRepository decisionRecordRepository;
    private final IssueRepository issueRepository;
    private final MeetingMemberRepository meetingMemberRepository;
    private final UserRepository userRepository;

    /**
     * DR-08: 결정문 조회 (타 담당자 구현 유지)
     */
    @Override
    public DecisionRecordResponseDto getDecisionRecord(Long issueId, Long userId) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        DecisionRecord decisionRecord = decisionRecordRepository.findByIssueId(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_RECORD_NOT_FOUND));

        return DecisionRecordResponseDto.builder()
                .id(decisionRecord.getId())
                .issueName("금요일 배포 진행 여부")
                .routes(List.of("8팀", "백엔드"))
                .decider("함지수")
                .decisionOpinion(List.of("금요일18:00배포진행", "배포시 db포함"))
                .decisionReason("이유가 충분하고 합리적입니다.")
                .prReason(List.of("QA통과", "마이그레이션 분리로 리스크 감소"))
                .todos(List.of("월요일 아침에 서버 상태 확인", "부하테스트 한번 더 하기"))
                .aiCommitSummary(decisionRecord.getAiCommitSummary())
                .createdAt(decisionRecord.getCreatedAt())
                .build();
    }

    /**
     * 안건 생성 (결정권자 미지정 시 생성자 자동 설정)
     */
    @Override
    @Transactional
    public IssueResponse create(Long meetingId, Long userId, IssueCreateRequest request) {
        validateMeetingMember(meetingId, userId);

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

    /**
     * 회의별 최상위 안건을 조회하고 하위 안건을 트리로 구성
     */
    @Override
    public List<IssueListResponse> findByMeetingId(Long meetingId, Long userId) {
        validateMeetingMember(meetingId, userId);

        List<Issue> allIssues = issueRepository.findByMeetingIdOrderByCreatedAtAsc(meetingId);
        if (allIssues.isEmpty()) {
            return List.of();
        }

        Map<Long, List<Issue>> childrenMap = allIssues.stream()
                .filter(issue -> issue.getParentIssue() != null)
                .collect(Collectors.groupingBy(Issue::getParentIssue));

        return allIssues.stream()
                .filter(issue -> issue.getParentIssue() == null)
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .map(issue -> IssueListResponse.from(issue, 0, buildSubTree(childrenMap, issue.getId())))
                .collect(Collectors.toList());
    }

    /**
     * 하위 안건 트리 구성 (N+1 방지: 메모리에서 연결)
     */
    private List<IssueListResponse> buildSubTree(Map<Long, List<Issue>> childrenMap, Long parentIssueId) {
        List<Issue> children = childrenMap.getOrDefault(parentIssueId, List.of());
        return children.stream()
                .map(child -> IssueListResponse.from(child, 0, buildSubTree(childrenMap, child.getId())))
                .collect(Collectors.toList());
    }

    /**
     * 안건 상세 조회 (하위 안건 포함)
     */
    @Override
    public IssueDetailResponse findById(Long issueId, Long userId) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        List<Issue> allIssues = issueRepository.findByMeetingIdOrderByCreatedAtAsc(issue.getMeetingId());
        Map<Long, List<Issue>> childrenMap = allIssues.stream()
                .filter(i -> i.getParentIssue() != null)
                .collect(Collectors.groupingBy(Issue::getParentIssue));

        List<IssueListResponse> subIssues = buildSubTree(childrenMap, issueId);

        // User 정보 조회
        List<Long> userIds = List.of(issue.getMaintainer(), issue.getCreatedBy());
        Map<Long, User> userMap = userRepository.findByIdIn(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        User maintainer = userMap.get(issue.getMaintainer());
        User creator = userMap.get(issue.getCreatedBy());

        return IssueDetailResponse.builder()
                .id(issue.getId())
                .name(issue.getIssueName())
                .detail(issue.getIssueDetail())
                .status(issue.getStatus().name())
                .parentIssueId(issue.getParentIssue())
                .maintainer(MaintainerResponse.builder()
                        .id(issue.getMaintainer())
                        .displayName(maintainer != null ? maintainer.getDisplayName() : "Unknown")
                        .build())
                .createdBy(MaintainerResponse.builder()
                        .id(issue.getCreatedBy())
                        .displayName(creator != null ? creator.getDisplayName() : "Unknown")
                        .build())
                .createdAt(issue.getCreatedAt())
                .updatedAt(issue.getUpdatedAt())
                .closedAt(issue.getClosedAt())
                .subIssues(subIssues)
                .build();
    }

    /**
     * 하위 안건 생성 (상위 안건 결정권자 상속)
     */
    @Override
    @Transactional
    public SubIssueResponse createSubIssue(Long issueId, Long userId, SubIssueCreateRequest request) {
        Issue parentIssue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_PARENT_NOT_FOUND));
        validateMeetingMember(parentIssue.getMeetingId(), userId);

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

    /**
     * 안건 수정 (maintainer 전용)
     */
    @Override
    @Transactional
    public IssueDetailResponse update(Long issueId, Long userId, IssueUpdateRequest request) {
        Issue issue = getIssueWithMaintainerCheck(issueId, userId);
        validateMeetingMember(issue.getMeetingId(), userId);

        String name = request.getName() != null ? request.getName() : issue.getIssueName();
        String detail = request.getDetail() != null ? request.getDetail() : issue.getIssueDetail();

        issue.update(name, detail);
        return findById(issueId, userId);
    }

    /**
     * 안건 재오픈 (maintainer 전용, CLOSED 상태만 허용)
     */
    @Override
    @Transactional
    public void reopen(Long issueId, Long userId) {
        Issue issue = getIssueWithMaintainerCheck(issueId, userId);
        validateMeetingMember(issue.getMeetingId(), userId);

        if (!issue.isClosed()) {
            throw new CustomException(ErrorCode.ISSUE_NOT_CLOSED);
        }

        issue.reopen();
    }

    /**
     * 회의 멤버 여부를 검증한다.
     */
    private void validateMeetingMember(Long meetingId, Long userId) {
        if (!meetingMemberRepository.existsByMeetingIdAndUserId(meetingId, userId)) {
            throw new CustomException(ErrorCode.MEETING_NOT_MEMBER);
        }
    }

    /**
     * maintainer 권한 체크
     */
    private Issue getIssueWithMaintainerCheck(Long issueId, Long userId) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));

        if (!issue.getMaintainer().equals(userId)) {
            throw new CustomException(ErrorCode.ISSUE_NOT_MAINTAINER);
        }

        return issue;
    }
}
