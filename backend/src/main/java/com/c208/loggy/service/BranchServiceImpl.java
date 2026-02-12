package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.BranchCreateRequest;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.entity.Chat;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.repository.*;
import com.c208.loggy.repository.BranchChatStatsRepository.BranchCommitStats;
import com.c208.loggy.type.ChatScopeType;
import com.c208.loggy.dto.request.NotificationCreateCommand;
import com.c208.loggy.type.NotificationRefType;
import com.c208.loggy.type.NotificationType;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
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
    private final MeetingRepository meetingRepository;
    private final BranchChatStatsRepository branchChatStatsRepository;
    private final UserRepository userRepository;
    private final ChatRepository chatRepository;
    private final ChatRedisService chatRedisService;
    private final SimpMessagingTemplate messagingTemplate;
    private final NotificationService notificationService;

    /**
     * 브랜치 생성: 안건 존재/회의 참여자 여부/중복 이름을 검증한다.
     */
    @Override
    @Transactional
    public BranchResponse create(Long issueId, Long userId, BranchCreateRequest request) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));

        validateMeetingMember(issue.getMeetingId(), userId);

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
        
        // WebSocket broadcast
        BranchResponse response = BranchResponse.from(branch);
        broadcastBranchEvent(issueId, "CREATED", response);

        // Notify Issue Maintainer (if not self)
        if (!issue.getMaintainer().equals(userId)) {
            Long teamId = meetingRepository.findById(issue.getMeetingId())
                    .map(m -> m.getTeamId()).orElse(null);
            notificationService.create(NotificationCreateCommand.builder()
                    .userId(issue.getMaintainer())
                    .type(NotificationType.PROPOSAL)
                    .title("새로운 브랜치 제안")
                    .body("새 브랜치 제안이 도착했습니다: " + branch.getName())
                    .refType(NotificationRefType.REPO)
                    .refId(issue.getMeetingId())
                    .refDetailId(issue.getId())
                    .teamId(teamId)
                    .build());
        }
        
        return response;
    }

    /**
     * 브랜치 목록 조회: 브랜치 리스트와 commitCount를 반환한다.
     */
    @Override
    public List<BranchListResponse> findByIssueId(Long issueId, Long userId) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        List<Branch> branches = branchRepository.findByIssueIdOrderByCreatedAtAsc(issueId);
        if (branches.isEmpty()) {
            return List.of();
        }

        List<Long> branchIds = branches.stream().map(Branch::getId).toList();
        Map<Long, BranchCommitStats> statsMap = branchChatStatsRepository.findCommitStatsByBranchIds(branchIds)
                .stream()
                .collect(Collectors.toMap(BranchCommitStats::branchId, s -> s));

        // User 정보 조회
        List<Long> creatorIds = branches.stream()
                .map(Branch::getCreatedBy)
                .distinct()
                .toList();
        Map<Long, User> userMap = userRepository.findByIdIn(creatorIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        return branches.stream()
                .map(branch -> {
                    BranchCommitStats stats = statsMap.get(branch.getId());
                    long commitCount = stats != null ? stats.commitCount() : 0L;
                    User creator = userMap.get(branch.getCreatedBy());
                    return BranchListResponse.builder()
                            .id(branch.getId())
                            .name(branch.getName())
                            .status(branch.getStatus().name())
                            .createdBy(CreatorResponse.builder()
                                    .id(branch.getCreatedBy())
                                    .displayName(creator != null ? creator.getDisplayName() : "Unknown")
                                    .build())
                            .commitCount((int) commitCount)
                            .build();
                })
                .collect(Collectors.toList());
    }

    /**
     * 브랜치 상세 조회: 브랜치 정보와 commitCount를 반환한다.
     */
    @Override
    public BranchDetailResponse findById(Long branchId, Long userId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));

        Issue issue = issueRepository.findById(branch.getIssueId())
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        BranchCommitStats stats = branchChatStatsRepository.findCommitStatsByBranchIds(List.of(branchId))
                .stream()
                .findFirst()
                .orElse(null);
        long commitCount = stats != null ? stats.commitCount() : 0L;

        // User 정보 조회
        User creator = userRepository.findById(branch.getCreatedBy()).orElse(null);

        return BranchDetailResponse.builder()
                .id(branch.getId())
                .issueId(branch.getIssueId())
                .name(branch.getName())
                .description(branch.getDescription())
                .status(branch.getStatus().name())
                .createdBy(CreatorResponse.builder()
                        .id(branch.getCreatedBy())
                        .displayName(creator != null ? creator.getDisplayName() : "Unknown")
                        .build())
                .createdAt(branch.getCreatedAt())
                .commitCount((int) commitCount)
                .build();
    }

    /**
     * 브랜치 입장: 브랜치 존재 및 회의 참여자 여부를 검증한다.
     */
    @Override
    public void join(Long branchId, Long userId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));

        Issue issue = issueRepository.findById(branch.getIssueId())
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));

        validateMeetingMember(issue.getMeetingId(), userId);
    }

    /**
     * 브랜치 채택: 진행 중 브랜치를 ACCEPTED로 전환한다.
     */
    @Override
    @Transactional
    public void accept(Long branchId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));

        if (!branch.isInProgress()) {
            throw new CustomException(ErrorCode.BRANCH_ALREADY_CLOSED);
        }

        branch.accept();
        chatRedisService.deleteAllMessages(ChatScopeType.BRANCH, branchId);
        Issue issue = issueRepository.findById(branch.getIssueId()).orElseThrow();
        Long teamId = meetingRepository.findById(issue.getMeetingId())
                .map(m -> m.getTeamId()).orElse(null);

        // Notify Branch Creator
        notificationService.create(NotificationCreateCommand.builder()
                .userId(branch.getCreatedBy())
                .type(NotificationType.MENTION)
                .title("제안 수락됨")
                .body("브랜치 제안이 수락되었습니다: " + branch.getName())
                .refType(NotificationRefType.REPO)
                .refId(issue.getMeetingId())
                .refDetailId(issue.getId())
                .teamId(teamId)
                .build());
    }

    /**
     * 브랜치 기각: 진행 중 브랜치를 REJECTED로 전환한다.
     */
    @Override
    @Transactional
    public void reject(Long branchId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));

        if (!branch.isInProgress()) {
            throw new CustomException(ErrorCode.BRANCH_ALREADY_CLOSED);
        }

        branch.reject();
        chatRedisService.deleteAllMessages(ChatScopeType.BRANCH, branchId);
        Issue issue = issueRepository.findById(branch.getIssueId()).orElseThrow();
        Long teamId = meetingRepository.findById(issue.getMeetingId())
                .map(m -> m.getTeamId()).orElse(null);

        // Notify Branch Creator
        notificationService.create(NotificationCreateCommand.builder()
                .userId(branch.getCreatedBy())
                .type(NotificationType.MENTION)
                .title("제안 기각됨")
                .body("브랜치 제안이 기각되었습니다: " + branch.getName())
                .refType(NotificationRefType.REPO)
                .refId(issue.getMeetingId())
                .refDetailId(issue.getId())
                .teamId(teamId)
                .build());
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
     * 브랜치에서 일어났던 커밋채팅들을 조회한다.
     */
    @Override
    public List<Chat> getBranchChats(Long branchId) {
        return chatRepository.findByScopeTypeAndScopeIdOrderBySeqAsc(ChatScopeType.BRANCH, branchId);
    }

     /**
     * WebSocket을 통해 이슈 참여자들에게 Branch 이벤트를 브로드캐스트
     */
    private void broadcastBranchEvent(Long issueId, String eventType, Object payload) {
        String destination = String.format("/sub/issues/%d/branches", issueId);
        Map<String, Object> message = Map.of(
                "eventType", eventType,
                "data", payload
        );
        messagingTemplate.convertAndSend(destination, message);
    }
}
