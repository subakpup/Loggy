package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.MeetingCreateRequest;
import com.c208.loggy.dto.request.NotificationCreateCommand;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.entity.meeting.*;
import com.c208.loggy.entity.team.Team;
import com.c208.loggy.entity.team.TeamMember;
import com.c208.loggy.repository.*;
import com.c208.loggy.type.*;
import com.c208.loggy.dto.redis.ChatMessageDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeetingServiceImpl implements MeetingService {

    private final MeetingRepository meetingRepository;
    private final MeetingMemberRepository meetingMemberRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final UserRepository userRepository;
    private final IssueRepository issueRepository;
    private final BranchRepository branchRepository;
    private final NotificationService notificationService;
    private final ChatService chatService;
    private final ChatRedisService chatRedisService;
    private final org.springframework.messaging.simp.SimpMessagingTemplate messagingTemplate;

    /**
     * 회의를 생성하고 생성자를 OWNER, 참여자를 MEMBER로 등록한다.
     */
    @Override
    @Transactional
    public MeetingResponse create(Long teamId, Long userId, MeetingCreateRequest request) {
        // 팀 존재 확인
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new CustomException(ErrorCode.TEAM_NOT_FOUND));

        // 요청자가 팀 멤버인지 검증
        validateTeamMember(teamId, userId);

        // 참여자 검증 (참여자가 팀 멤버인지)
        List<Long> participantIds = request.getParticipantIds();
        if (participantIds == null) {
            participantIds = List.of();
        }
        if (!participantIds.isEmpty()) {
            Set<Long> teamUserIds = teamMemberRepository.findByTeamId(teamId).stream()
                    .map(TeamMember::getUserId)
                    .collect(Collectors.toSet());
            if (!teamUserIds.containsAll(participantIds)) {
                throw new CustomException(ErrorCode.TEAM_NOT_MEMBER);
            }
        }

        Meeting meeting = Meeting.builder()
                .teamId(teamId)
                .owner(userId)
                .name(request.getName())
                .build();
        meetingRepository.save(meeting);

        // 생성자를 OWNER로 추가
        MeetingMember owner = MeetingMember.builder()
                .meetingId(meeting.getId())
                .userId(userId)
                .role(MeetingMemberRole.OWNER)
                .build();
        meetingMemberRepository.save(owner);

        // 참여자들을 MEMBER로 추가
        for (Long participantId : participantIds) {
            if (!participantId.equals(userId)) {
                MeetingMember member = MeetingMember.builder()
                        .meetingId(meeting.getId())
                        .userId(participantId)
                        .role(MeetingMemberRole.MEMBER)
                        .build();
                meetingMemberRepository.save(member);
            }
        }

        sendMeetingInvites(meeting, userId, participantIds);
        broadcastMeetingCreated(meeting, team.getName(), userId);

        return MeetingResponse.from(meeting);
    }

    /**
     * 팀 기준 회의 목록을 최신순으로 조회한다. (사용자가 멤버인 회의만)
     */
    @Override
    public List<MeetingListResponse> findByTeamId(Long teamId, Long userId) {
        validateTeamMember(teamId, userId);

        List<Meeting> meetings = meetingRepository.findByTeamIdOrderByCreatedAtDesc(teamId);
        if (meetings.isEmpty()) {
            return List.of();
        }

        // Filter to only meetings where user is a member
        Set<Long> userMeetingIds = meetingMemberRepository.findByUserId(userId).stream()
                .map(mm -> mm.getMeetingId())
                .collect(Collectors.toSet());
        
        List<Meeting> userMeetings = meetings.stream()
                .filter(m -> userMeetingIds.contains(m.getId()))
                .toList();
        
        if (userMeetings.isEmpty()) {
            return List.of();
        }

        List<Long> meetingIds = userMeetings.stream().map(Meeting::getId).toList();
        Map<Long, Long> counts = meetingMemberRepository.countByMeetingIdIn(meetingIds).stream()
                .collect(Collectors.toMap(
                        MeetingMemberRepository.MeetingMemberCountView::getMeetingId,
                        MeetingMemberRepository.MeetingMemberCountView::getMemberCount));

        return userMeetings.stream()
                .map(m -> MeetingListResponse.from(
                        m,
                        counts.getOrDefault(m.getId(), 0L).intValue()))
                .collect(Collectors.toList());
    }

    /**
     * 회의 상세 정보를 조회하고 참여자 응답을 구성한다.
     */
    @Override
    public MeetingDetailResponse findById(Long meetingId, Long userId) {
        validateMeetingMember(meetingId, userId);

        Meeting meeting = meetingRepository.findByIdWithMembers(meetingId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_FOUND));

        List<Long> userIds = meeting.getMembers().stream().map(MeetingMember::getUserId).toList();
        Map<Long, User> userMap = userRepository.findByIdIn(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        List<MeetingMemberResponse> memberResponses = meeting.getMembers().stream()
                .map(m -> {
                    User user = userMap.get(m.getUserId());
                    return MeetingMemberResponse.builder()
                            .userId(m.getUserId())
                            .displayName(user != null ? user.getDisplayName() : "Unknown")
                            .status(user != null ? user.getStatus().name() : "OFFLINE")
                            .role(m.getRole().name())
                            .build();
                })
                .toList();

        return MeetingDetailResponse.builder()
                .id(meeting.getId())
                .ownerId(meeting.getOwner())
                .name(meeting.getName())
                .status(meeting.getStatus().name())
                .createdAt(meeting.getCreatedAt())
                .startedAt(meeting.getStartedAt())
                .finishedAt(meeting.getFinishedAt())
                .members(memberResponses)
                .build();
    }

    /**
     * 사용자 회의 참여 여부를 검증한다.
     */
    @Override
    public void join(Long meetingId, Long userId) {
        validateMeetingMember(meetingId, userId);
    }

    /**
     * Owner 권한으로 회의를 시작 상태로 전환한다.
     */
    @Override
    @Transactional
    public void start(Long meetingId, Long userId) {
        Meeting meeting = getMeetingWithOwnerCheck(meetingId, userId);
        if (meeting.getStatus() != MeetingStatus.CREATED) {
            throw new CustomException(ErrorCode.MEETING_ALREADY_STARTED);
        }
        meeting.start();
        notifyMeetingStarted(meeting, userId);

        // 회의 상태 변경 WebSocket 브로드캐스트
        broadcastMeetingStatusChange(meeting, "STARTED");

        // 시스템 메시지 전송
        try {
            ChatMessageDto systemMessage = ChatMessageDto.builder()
                    .scopeType(ChatScopeType.MEETING)
                    .scopeId(meetingId)
                    .userId(userId) // 스타터 ID 사용 (시스템 메시지로 표시됨)
                    .content("회의가 시작 되었습니다. (" + java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").format(java.time.LocalDateTime.now()) + ")")
                    .chatType(ChatType.SYSTEM)
                    .build();

            // 1. Redis 저장
            chatService.sendMessage(systemMessage);

            // 2. WebSocket 브로드캐스트
            messagingTemplate.convertAndSend("/sub/chats/meeting/" + meetingId, systemMessage);

        } catch (Exception e) {
            // 시스템 메시지 전송 실패해도 회의 시작은 유지
            System.err.println("Failed to send system message: " + e.getMessage());
        }
    }

    /**
     * Owner 권한으로 회의를 종료하고 종료 응답을 반환한다.
     */
    @Override
    @Transactional
    public MeetingResponse end(Long meetingId, Long userId) {
        Meeting meeting = getMeetingWithOwnerCheck(meetingId, userId);
        if (meeting.getStatus() == MeetingStatus.FINISHED) {
            throw new CustomException(ErrorCode.MEETING_ALREADY_FINISHED);
        }
        if (meeting.getStatus() == MeetingStatus.CREATED) {
            throw new CustomException(ErrorCode.MEETING_NOT_STARTED);
        }
        meeting.end();

        // 회의 상태 변경 WebSocket 브로드캐스트
        broadcastMeetingStatusChange(meeting, "ENDED");

        purgeEphemeralChats(meeting.getId());
        return MeetingResponse.from(meeting);
    }

    private void purgeEphemeralChats(Long meetingId) {
        try {
            chatRedisService.deleteAllMessages(ChatScopeType.MEETING, meetingId);

            List<Issue> issues = issueRepository.findByMeetingIdOrderByCreatedAtAsc(meetingId);
            for (Issue issue : issues) {
                chatRedisService.deleteAllMessages(ChatScopeType.ISSUE, issue.getId());
            }

            List<Long> issueIds = issues.stream().map(Issue::getId).toList();
            if (!issueIds.isEmpty()) {
                List<Branch> branches = branchRepository.findByIssueIdIn(issueIds);
                for (Branch branch : branches) {
                    chatRedisService.deleteAllMessages(ChatScopeType.BRANCH, branch.getId());
                }
            }
        } catch (Exception e) {
            System.err.println("Redis purge failed: " + e.getMessage());
        }
    }

    /**
     * 회의 상태 변경 WebSocket 브로드캐스트
     */
    private void broadcastMeetingStatusChange(Meeting meeting, String eventType) {
        try {
            String destination = "/sub/meetings/" + meeting.getId() + "/status";
            MeetingStatusEventResponse response = MeetingStatusEventResponse.builder()
                    .eventType(eventType)
                    .meetingId(meeting.getId())
                    .status(meeting.getStatus().name())
                    .startedAt(meeting.getStartedAt())
                    .finishedAt(meeting.getFinishedAt())
                    .build();
            messagingTemplate.convertAndSend(destination, response);
        } catch (Exception e) {
            System.err.println("Failed to broadcast meeting status change: " + e.getMessage());
        }
    }

    /**
     * 회의 생성 이벤트 WebSocket 브로드캐스트
     */
    private void broadcastMeetingCreated(Meeting meeting, String teamName, Long creatorId) {
        try {
            User creator = userRepository.findById(creatorId).orElse(null);
            List<TeamMember> members = teamMemberRepository.findByTeamId(meeting.getTeamId());
            TeamEventResponse response = TeamEventResponse.builder()
                    .eventType("MEETING_CREATED")
                    .teamId(meeting.getTeamId())
                    .teamName(teamName)
                    .userId(creatorId)
                    .userName(creator != null ? creator.getDisplayName() : "Unknown")
                    .build();

            for (TeamMember member : members) {
                messagingTemplate.convertAndSend("/sub/users/" + member.getUserId() + "/teams", response);
            }
        } catch (Exception e) {
            System.err.println("Failed to broadcast meeting created: " + e.getMessage());
        }
    }

    /**
     * 회의 초대 알림을 전송한다. (MEETING_INVITE)
     */
    private void sendMeetingInvites(Meeting meeting, Long ownerId, List<Long> participantIds) {
        if (participantIds == null || participantIds.isEmpty()) {
            return;
        }
        participantIds.stream()
                .filter(Objects::nonNull)
                .filter(id -> !id.equals(ownerId))
                .distinct()
                .forEach(targetUserId -> notificationService.create(
                        NotificationCreateCommand.builder()
                                .userId(targetUserId)
                                .type(NotificationType.MEETING_INVITE)
                                .title("회의 초대")
                                .body("회의에 초대되었습니다: " + meeting.getName())
                                .refType(NotificationRefType.REPO)
                                .refId(meeting.getId())
                                .refDetailId(null)
                                .teamId(meeting.getTeamId())
                                .build()
                ));
    }

    /**
     * 회의 시작 알림을 전송한다. (MEETING_START)
     */
    private void notifyMeetingStarted(Meeting meeting, Long starterId) {
        List<Long> memberIds = meetingMemberRepository.findByMeetingId(meeting.getId()).stream()
                .map(MeetingMember::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .filter(id -> !id.equals(starterId))
                .toList();
        if (memberIds.isEmpty()) {
            return;
        }
        for (Long targetUserId : memberIds) {
            notificationService.create(
                    NotificationCreateCommand.builder()
                            .userId(targetUserId)
                            .type(NotificationType.MEETING_START)
                            .title("회의 시작")
                            .body("회의가 시작되었습니다: " + meeting.getName())
                            .refType(NotificationRefType.REPO)
                            .refId(meeting.getId())
                            .refDetailId(null)
                            .teamId(meeting.getTeamId())
                            .build()
            );
        }
    }

    /**
     * 회의 내 이슈 현황 요약을 반환한다.
     */
    @Override
    public MeetingStatusResponse getStatus(Long meetingId, Long userId) {
        validateMeetingMember(meetingId, userId);

        int open = issueRepository.countByMeetingIdAndStatus(meetingId, IssueStatus.OPEN);
        int inReview = issueRepository.countByMeetingIdAndStatus(meetingId, IssueStatus.IN_REVIEW);
        int closed = issueRepository.countByMeetingIdAndStatus(meetingId, IssueStatus.CLOSED);

        return MeetingStatusResponse.builder()
                .openIssues(open)
                .inReviewIssues(inReview)
                .closedIssues(closed)
                .build();
    }

    /**
     * 회의 참여자 목록을 조회한다.
     */
    @Override
    public List<MeetingMemberResponse> getMembers(Long meetingId, Long userId) {
        validateMeetingMember(meetingId, userId);

        List<MeetingMember> members = meetingMemberRepository.findByMeetingId(meetingId);
        List<Long> userIds = members.stream().map(MeetingMember::getUserId).toList();
        Map<Long, User> userMap = userRepository.findByIdIn(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        return members.stream()
                .map(m -> {
                    User user = userMap.get(m.getUserId());
                    return MeetingMemberResponse.builder()
                            .userId(m.getUserId())
                            .displayName(user != null ? user.getDisplayName() : "Unknown")
                            .status(user != null ? user.getStatus().name() : "OFFLINE")
                            .role(m.getRole().name())
                            .build();
                })
                .toList();
    }

    /**
     * 팀 멤버 여부를 검증한다.
     */
    private void validateTeamMember(Long teamId, Long userId) {
        if (!teamMemberRepository.existsByTeamIdAndUserId(teamId, userId)) {
            throw new CustomException(ErrorCode.TEAM_NOT_MEMBER);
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
     * 회의와 사용자 권한을 조회하고 Owner 여부를 확인한다.
     */
    private Meeting getMeetingWithOwnerCheck(Long meetingId, Long userId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_FOUND));
        if (meeting.getOwner() != null) {
            if (!meeting.getOwner().equals(userId)) {
                throw new CustomException(ErrorCode.MEETING_NOT_OWNER);
            }
            return meeting;
        }

        MeetingMember member = meetingMemberRepository.findByMeetingIdAndUserId(meetingId, userId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_MEMBER));
        if (!member.isOwner()) {
            throw new CustomException(ErrorCode.MEETING_NOT_OWNER);
        }
        return meeting;
    }
}
