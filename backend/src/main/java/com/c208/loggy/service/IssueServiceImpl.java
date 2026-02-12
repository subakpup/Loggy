package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.entity.Chat;
import com.c208.loggy.entity.DecisionRecord;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.entity.meeting.MeetingMember;
import com.c208.loggy.repository.*;
import com.c208.loggy.type.ChatScopeType;
import com.c208.loggy.repository.BranchRepository;
import com.c208.loggy.repository.DecisionRecordRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingMemberRepository;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.NotificationRefType;
import com.c208.loggy.type.NotificationType;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class IssueServiceImpl implements IssueService {

    private final BranchRepository branchRepository;
    private final DecisionRecordRepository decisionRecordRepository;
    private final IssueRepository issueRepository;
    private final MeetingMemberRepository meetingMemberRepository;
    private final MeetingRepository meetingRepository;
    private final UserRepository userRepository;
    private final ChatRepository chatRepository;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;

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
                .parentIssue(request.getParentId()) // 부모 이슈 ID 설정
                .build();

        issueRepository.save(issue);
        
        // WebSocket broadcast to all meeting participants
        IssueResponse response = IssueResponse.from(issue);
        broadcastIssueEvent(meetingId, "CREATED", response);

        // Notify all meeting members about new issue
        
        // Notify
        notifyIssueCreated(issue, userId);
        
        return response;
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

        // Get branch counts for all issues in one query
        List<Long> issueIds = allIssues.stream().map(Issue::getId).toList();
        Map<Long, Long> branchCountMap = branchRepository.countByIssueIds(issueIds).stream()
                .collect(Collectors.toMap(
                        row -> (Long) row[0],
                        row -> (Long) row[1]
                ));

        Map<Long, List<Issue>> childrenMap = allIssues.stream()
                .filter(issue -> issue.getParentIssue() != null)
                .collect(Collectors.groupingBy(Issue::getParentIssue));

        return allIssues.stream()
                .filter(issue -> issue.getParentIssue() == null)
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .map(issue -> IssueListResponse.from(
                        issue,
                        branchCountMap.getOrDefault(issue.getId(), 0L).intValue(),
                        buildSubTree(childrenMap, issue.getId(), branchCountMap)))
                .collect(Collectors.toList());
    }

    /**
     * 하위 안건 트리 구성 (N+1 방지: 메모리에서 연결)
     */
    private List<IssueListResponse> buildSubTree(Map<Long, List<Issue>> childrenMap, Long parentIssueId, Map<Long, Long> branchCountMap) {
        List<Issue> children = childrenMap.getOrDefault(parentIssueId, List.of());
        return children.stream()
                .map(child -> IssueListResponse.from(
                        child,
                        branchCountMap.getOrDefault(child.getId(), 0L).intValue(),
                        buildSubTree(childrenMap, child.getId(), branchCountMap)))
                .collect(Collectors.toList());
    }

    /**
     * 안건 상세 조회 (하위 안건 + 브랜치별 커밋 내역 포함)
     * PR 작성 시 브랜치별 커밋을 참고할 수 있도록 branches 데이터를 함께 반환한다.
     */
    @Override
    public IssueDetailResponse findById(Long issueId, Long userId) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        // 하위 안건 트리 구성
        List<Issue> allIssues = issueRepository.findByMeetingIdOrderByCreatedAtAsc(issue.getMeetingId());
        
        // Get branch counts for sub-issues
        List<Long> issueIds = allIssues.stream().map(Issue::getId).toList();
        Map<Long, Long> branchCountMap = branchRepository.countByIssueIds(issueIds).stream()
                .collect(Collectors.toMap(
                        row -> (Long) row[0],
                        row -> (Long) row[1]
                ));
        
        Map<Long, List<Issue>> childrenMap = allIssues.stream()
                .filter(i -> i.getParentIssue() != null)
                .collect(Collectors.groupingBy(Issue::getParentIssue));

        List<IssueListResponse> subIssues = buildSubTree(childrenMap, issueId, branchCountMap);

        // User 정보 조회
        List<Long> userIds = List.of(issue.getMaintainer(), issue.getCreatedBy());
        Map<Long, User> userMap = userRepository.findByIdIn(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        User maintainer = userMap.get(issue.getMaintainer());
        User creator = userMap.get(issue.getCreatedBy());

        // 브랜치 목록 조회 및 각 브랜치의 커밋 내역 조회
        List<Branch> branches = branchRepository.findByIssueIdOrderByCreatedAtAsc(issueId);
        List<BranchCommitResponse> branchResponses = branches.stream()
                .map(this::toBranchCommitResponse)
                .toList();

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
                .branches(branchResponses)
                .build();
    }

    /**
     * 브랜치 엔티티를 커밋 내역이 포함된 응답 DTO로 변환한다.
     */
    private BranchCommitResponse toBranchCommitResponse(Branch branch) {
        List<Chat> commits = chatRepository.findByScopeTypeAndScopeIdOrderBySeqAsc(
                ChatScopeType.BRANCH, branch.getId());

        return BranchCommitResponse.builder()
                .id(branch.getId())
                .name(branch.getName())
                .commits(commits.stream()
                        .map(chat -> BranchCommitResponse.CommitResponse.builder()
                                .id(chat.getId())
                                .content(chat.getContent())
                                .chatType(chat.getChatType().name().toLowerCase())
                                .build())
                        .toList())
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
        
        // WebSocket broadcast to all meeting participants
        SubIssueResponse response = SubIssueResponse.from(subIssue);
        broadcastIssueEvent(parentIssue.getMeetingId(), "SUB_CREATED", response);
        
        notifyIssueCreated(subIssue, userId);

        return response;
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
        notifyIssueReopened(issue, userId);
    }

    /**
     * 안건 재오픈 알림을 전송한다. (REOPEN)
     */
    private void notifyIssueReopened(Issue issue, Long actorId) {
        List<Long> memberIds = meetingMemberRepository.findByMeetingId(issue.getMeetingId()).stream()
                .map(MeetingMember::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .filter(id -> !id.equals(actorId))
                .toList();
        if (memberIds.isEmpty()) {
            return;
        }
        Long teamId = meetingRepository.findById(issue.getMeetingId())
                .map(m -> m.getTeamId()).orElse(null);
        for (Long targetUserId : memberIds) {
            notificationService.create(NotificationCreateCommand.builder()
                    .userId(targetUserId)
                    .type(NotificationType.REOPEN)
                    .title("안건 재오픈")
                    .body("안건이 재오픈되었습니다: " + issue.getIssueName())
                    .refType(NotificationRefType.REPO)
                    .refId(issue.getMeetingId())
                    .refDetailId(issue.getId())
                    .teamId(teamId)
                    .build());
        }
    }

    /**
     * 안건 생성 알림을 전송한다.
     */
    private void notifyIssueCreated(Issue issue, Long actorId) {
        List<Long> memberIds = meetingMemberRepository.findByMeetingId(issue.getMeetingId()).stream()
                .map(MeetingMember::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .filter(id -> !id.equals(actorId))
                .toList();

        if (memberIds.isEmpty()) return;

        Long teamId = meetingRepository.findById(issue.getMeetingId())
                .map(m -> m.getTeamId()).orElse(null);
        for (Long targetUserId : memberIds) {
            notificationService.create(NotificationCreateCommand.builder()
                    .userId(targetUserId)
                    .type(NotificationType.MENTION)
                    .title("새로운 안건")
                    .body("새 안건이 등록되었습니다: " + issue.getIssueName())
                    .refType(NotificationRefType.REPO)
                    .refId(issue.getMeetingId())
                    .refDetailId(issue.getId())
                    .teamId(teamId)
                    .build());
        }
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

    /**
     * WebSocket을 통해 회의 참여자들에게 Issue 이벤트를 브로드캐스트
     */
    private void broadcastIssueEvent(Long meetingId, String eventType, Object payload) {
        String destination = String.format("/sub/meetings/%d/issues", meetingId);
        Map<String, Object> message = Map.of(
                "eventType", eventType,
                "data", payload
        );
        messagingTemplate.convertAndSend(destination, message);
    }
}
