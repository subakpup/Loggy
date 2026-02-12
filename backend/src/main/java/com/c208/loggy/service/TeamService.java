package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.team.Team;
import com.c208.loggy.entity.team.TeamInvite;
import com.c208.loggy.entity.team.TeamMember;
import com.c208.loggy.repository.TeamInviteRepository;
import com.c208.loggy.repository.TeamMemberRepository;
import com.c208.loggy.repository.TeamRepository;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.InviteStatus;
import com.c208.loggy.type.NotificationRefType;
import com.c208.loggy.type.NotificationType;
import com.c208.loggy.type.TeamMemberRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeamService {

    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final TeamInviteRepository teamInviteRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * 팀 생성 - 생성자를 Leader로 등록
     */
    @Transactional
    public TeamResponse createTeam(Long userId, TeamCreateRequest request) {
        Team team = Team.builder()
                .name(request.getName())
                .build();
        teamRepository.save(team);

        TeamMember leader = TeamMember.builder()
                .teamId(team.getId())
                .userId(userId)
                .role(TeamMemberRole.LEADER)
                .build();
        teamMemberRepository.save(leader);

        return TeamResponse.from(team);
    }

    /**
     * 내 팀 목록 조회
     */
    public List<TeamListResponse> getMyTeams(Long userId) {
        List<TeamMember> myMemberships = teamMemberRepository.findByUserId(userId);

        return myMemberships.stream()
                .map(membership -> {
                    Team team = teamRepository.findById(membership.getTeamId()).orElseThrow(() -> new CustomException(ErrorCode.TEAM_NOT_FOUND));
                    int memberCount = teamMemberRepository.countByTeamId(team.getId());
                    return TeamListResponse.of(team, memberCount, membership.getRole().name());
                })
                .collect(Collectors.toList());
    }

    /**
     * 팀 상세 조회
     */
    public TeamDetailResponse getTeamDetail(Long teamId, Long userId) {
        Team team = getTeamOrThrow(teamId);

        validateTeamMember(teamId, userId);

        List<TeamMember> members = teamMemberRepository.findByTeamId(teamId);

        Long leaderId = members.stream()
                .filter(TeamMember::isLeader)
                .map(TeamMember::getUserId)
                .findFirst()
                .orElse(null);

        List<Long> userIds = members.stream()
                .map(TeamMember::getUserId)
                .collect(Collectors.toList());
        Map<Long, User> userMap = userRepository.findByIdIn(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        List<TeamMemberResponse> memberResponses = members.stream()
                .map(m -> {
                    User user = userMap.get(m.getUserId());
                    return TeamMemberResponse.builder()
                            .userId(m.getUserId())
                            .displayName(user != null ? user.getDisplayName() : "Unknown")
                            .email(user != null ? user.getEmail() : "")
                            .role(m.getRole().name())
                            .joinedAt(m.getJoinedAt())
                            .build();
                })
                .collect(Collectors.toList());

        return TeamDetailResponse.of(team, leaderId, memberResponses);
    }

    /**
     * 팀 정보 수정 (리더만)
     */
    @Transactional
    public TeamResponse updateTeam(Long teamId, Long userId, TeamUpdateRequest request) {
        validateTeamLeader(teamId, userId);

        Team team = getTeamOrThrow(teamId);
        team.updateName(request.getName());

        return TeamResponse.from(team);
    }

    /**
     * 팀 삭제 (리더만)
     */
    @Transactional
    public void deleteTeam(Long teamId, Long userId) {
        validateTeamLeader(teamId, userId);

        // 팀 삭제 전에 모든 멤버에게 이벤트 브로드캐스트
        List<TeamMember> members = teamMemberRepository.findByTeamId(teamId);
        Team team = getTeamOrThrow(teamId);

        for (TeamMember member : members) {
            if (!member.getUserId().equals(userId)) {
                try {
                    TeamEventResponse response = TeamEventResponse.builder()
                            .eventType("TEAM_DELETED")
                            .teamId(teamId)
                            .teamName(team.getName())
                            .userId(member.getUserId())
                            .userName(null)
                            .build();
                    messagingTemplate.convertAndSend("/sub/users/" + member.getUserId() + "/teams", response);
                } catch (Exception e) {
                    log.warn("Failed to broadcast team delete event to user {}", member.getUserId(), e);
                }
            }
        }

        teamRepository.deleteById(teamId);
    }

    /**
     * 사용자 검색
     */
    public PageResponse<UserSearchResponse> searchUsers(Long teamId, Long userId,
                                                        String keyword, Pageable pageable) {
        validateTeamMember(teamId, userId);

        Page<User> users = userRepository.searchByKeyword(keyword, pageable);
        Page<UserSearchResponse> responses = users.map(UserSearchResponse::from);

        return PageResponse.from(responses);
    }

    /**
     * 팀원 초대
     */
    @Transactional
    public TeamInviteResponse inviteMember(Long teamId, Long inviterId, TeamInviteRequest request) {
        validateTeamMember(teamId, inviterId);

        Long targetUserId = request.getTargetUserId();

        // 대상 사용자 존재 확인
        User targetUser = userRepository.findById(targetUserId).orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        // 이미 팀 멤버인지 확인
        if (teamMemberRepository.existsByTeamIdAndUserId(teamId, targetUserId)) {
            throw new CustomException(ErrorCode.TEAM_ALREADY_MEMBER);
        }

        // 이미 PENDING 초대가 있는지 확인
        if (teamInviteRepository.existsByTeamIdAndTargetUserIdAndStatus(teamId, targetUserId, InviteStatus.PENDING)) {
            throw new CustomException(ErrorCode.INVITE_ALREADY_EXISTS);
        }

        Team team = getTeamOrThrow(teamId);
        User inviter = userRepository.findById(inviterId).orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        TeamInvite invite = TeamInvite.builder()
                .teamId(teamId)
                .inviterUserId(inviterId)
                .targetUserId(targetUserId)
                .expiresAt(LocalDateTime.now().plusDays(7))
                .build();
        teamInviteRepository.save(invite);

        try {
            notificationService.create(NotificationCreateCommand.builder()
                    .userId(targetUserId)
                    .type(NotificationType.TEAM_INVITE)
                    .title("팀 초대")
                    .body(inviter.getDisplayName() + "님이 " + team.getName() + " 팀에 초대했습니다.")
                    .refType(NotificationRefType.TEAM)
                    .refId(teamId)
                    .refDetailId(invite.getId())
                    .teamId(teamId)
                    .build());
        } catch (Exception ignored) {
            // 알림 실패는 초대 생성에 영향을 주지 않음 (best-effort)
        }

        return TeamInviteResponse.from(invite, team.getName(),
                inviter.getDisplayName(), targetUser.getDisplayName());
    }

    /**
     * 팀 초대 목록 조회
     */
    public List<TeamInviteResponse> getTeamInvites(Long teamId, Long userId) {
        validateTeamMember(teamId, userId);

        Team team = getTeamOrThrow(teamId);
        List<TeamInvite> invites = teamInviteRepository.findByTeamIdAndStatus(teamId, InviteStatus.PENDING);

        return invites.stream()
                .map(invite -> {
                    User inviter = userRepository.findById(invite.getInviterUserId()).orElse(null);
                    User target = userRepository.findById(invite.getTargetUserId()).orElse(null);
                    return TeamInviteResponse.from(invite, team.getName(),
                            inviter != null ? inviter.getDisplayName() : "Unknown",
                            target != null ? target.getDisplayName() : "Unknown");
                })
                .collect(Collectors.toList());
    }

    /**
     * 초대 응답 (수락/거절)
     */
    @Transactional
    public void respondToInvite(Long inviteId, Long userId, InviteResponseRequest request) {
        TeamInvite invite = teamInviteRepository.findById(inviteId)
                .orElseThrow(() -> new CustomException(ErrorCode.INVITE_NOT_FOUND));

        // 초대 대상자인지 확인
        if (!invite.getTargetUserId().equals(userId)) {
            throw new CustomException(ErrorCode.INVITE_NOT_TARGET_USER);
        }

        // 이미 응답했는지 확인
        if (!invite.isPending()) {
            throw new CustomException(ErrorCode.INVITE_ALREADY_RESPONDED);
        }

        // 만료 확인
        if (invite.isExpired()) {
            invite.expire();
            throw new CustomException(ErrorCode.INVITE_EXPIRED);
        }

        if (request.getAccept()) {
            invite.accept();
            teamInviteRepository.save(invite);

            // 팀 멤버로 추가
            TeamMember member = TeamMember.builder()
                    .teamId(invite.getTeamId())
                    .userId(userId)
                    .role(TeamMemberRole.MEMBER)
                    .build();
            teamMemberRepository.save(member);

            // 팀 이벤트 WebSocket 브로드캐스트 (새 멤버 가입)
            broadcastTeamEvent(invite.getTeamId(), "MEMBER_JOINED", userId);
        } else {
            invite.reject();
            teamInviteRepository.save(invite);
        }
    }

    /**
     * 초대 취소
     */
    @Transactional
    public void cancelInvite(Long teamId, Long inviteId, Long userId) {
        TeamInvite invite = teamInviteRepository.findById(inviteId)
                .orElseThrow(() -> new CustomException(ErrorCode.INVITE_NOT_FOUND));

        // 팀 ID 일치 확인
        if (!invite.getTeamId().equals(teamId)) {
            throw new CustomException(ErrorCode.INVITE_NOT_FOUND);
        }

        // 초대자이거나 리더인지 확인
        boolean isInviter = invite.getInviterUserId().equals(userId);
        boolean isLeader = isTeamLeader(teamId, userId);

        if (!isInviter && !isLeader) {
            throw new CustomException(ErrorCode.INVITE_NOT_INVITER);
        }

        invite.cancel();

        // 관련 알림 삭제 (best-effort)
        try {
            notificationService.deleteByTypeAndRef(
                    NotificationType.TEAM_INVITE,
                    NotificationRefType.TEAM,
                    teamId,
                    inviteId
            );
        } catch (Exception e) {
            // 알림 삭제 실패가 초대 취소에 영향을 주지 않음 (best-effort)
            log.warn("Failed to delete invite notification. teamId={}, inviteId={}, userId={}",
                    teamId, inviteId, userId, e);
        }
    }

    /**
     * 팀원 목록 조회
     */
    public List<TeamMemberResponse> getTeamMembers(Long teamId, Long userId) {
        validateTeamMember(teamId, userId);

        List<TeamMember> members = teamMemberRepository.findByTeamId(teamId);
        List<Long> userIds = members.stream()
                .map(TeamMember::getUserId)
                .collect(Collectors.toList());
        Map<Long, User> userMap = userRepository.findByIdIn(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        return members.stream()
                .map(m -> {
                    User user = userMap.get(m.getUserId());
                    return TeamMemberResponse.builder()
                            .userId(m.getUserId())
                            .displayName(user != null ? user.getDisplayName() : "Unknown")
                            .email(user != null ? user.getEmail() : "")
                            .role(m.getRole().name())
                            .joinedAt(m.getJoinedAt())
                            .build();
                })
                .collect(Collectors.toList());
    }

    /**
     * 팀원 추방 (리더만)
     */
    @Transactional
    public void removeMember(Long teamId, Long leaderId, Long targetUserId) {
        validateTeamLeader(teamId, leaderId);

        // 자기 자신 추방 불가
        if (leaderId.equals(targetUserId)) {
            throw new CustomException(ErrorCode.TEAM_CANNOT_REMOVE_SELF);
        }

        // 대상이 팀 멤버인지 확인
        if (!teamMemberRepository.existsByTeamIdAndUserId(teamId, targetUserId)) {
            throw new CustomException(ErrorCode.TEAM_NOT_MEMBER);
        }

        teamMemberRepository.deleteByTeamIdAndUserId(teamId, targetUserId);

        // 팀 이벤트 WebSocket 브로드캐스트 (추방된 사용자에게)
        broadcastTeamEventToUser(teamId, "MEMBER_KICKED", targetUserId);
    }

    /**
     * 팀 나가기 (리더는 불가)
     */
    @Transactional
    public void leaveTeam(Long teamId, Long userId) {
        TeamMember member = teamMemberRepository.findByTeamIdAndUserId(teamId, userId)
                .orElseThrow(() -> new CustomException(ErrorCode.TEAM_NOT_MEMBER));

        // 리더는 탈퇴 불가
        if (member.isLeader()) {
            throw new CustomException(ErrorCode.TEAM_LEADER_CANNOT_LEAVE);
        }

        teamMemberRepository.deleteByTeamIdAndUserId(teamId, userId);
    }

    /**
     * 리더 위임
     */
    @Transactional
    public void delegateLeader(Long teamId, Long currentLeaderId, LeaderDelegateRequest request) {
        validateTeamLeader(teamId, currentLeaderId);

        Long newLeaderId = request.getNewLeaderId();

        // 새 리더가 팀 멤버인지 확인
        TeamMember newLeader = teamMemberRepository.findByTeamIdAndUserId(teamId, newLeaderId)
                .orElseThrow(() -> new CustomException(ErrorCode.TEAM_NOT_MEMBER));

        // 현재 리더 -> MEMBER로 변경
        TeamMember currentLeader = teamMemberRepository.findByTeamIdAndUserId(teamId, currentLeaderId)
                .orElseThrow(() -> new CustomException(ErrorCode.TEAM_NOT_MEMBER));
        currentLeader.changeRole(TeamMemberRole.MEMBER);

        // 새 리더 -> LEADER로 변경
        newLeader.changeRole(TeamMemberRole.LEADER);
    }

    /**
     * 받은 초대 목록 조회
     */
    public List<TeamInviteResponse> getReceivedInvites(Long userId) {
        List<TeamInvite> invites = teamInviteRepository.findByTargetUserIdAndStatus(userId, InviteStatus.PENDING);

        return invites.stream()
                .map(invite -> {
                    Team team = teamRepository.findById(invite.getTeamId()).orElse(null);
                    User inviter = userRepository.findById(invite.getInviterUserId()).orElse(null);
                    User target = userRepository.findById(invite.getTargetUserId()).orElse(null);
                    return TeamInviteResponse.from(invite,
                            team != null ? team.getName() : "Unknown",
                            inviter != null ? inviter.getDisplayName() : "Unknown",
                            target != null ? target.getDisplayName() : "Unknown");
                })
                .collect(Collectors.toList());
    }

    private Team getTeamOrThrow(Long teamId) {
        return teamRepository.findById(teamId)
                .orElseThrow(() -> new CustomException(ErrorCode.TEAM_NOT_FOUND));
    }

    /**
     * 팀 이벤트를 해당 팀의 모든 멤버에게 브로드캐스트
     */
    private void broadcastTeamEvent(Long teamId, String eventType, Long targetUserId) {
        try {
            Team team = teamRepository.findById(teamId).orElse(null);
            User targetUser = userRepository.findById(targetUserId).orElse(null);

            if (team == null) return;

            List<TeamMember> members = teamMemberRepository.findByTeamId(teamId);

            TeamEventResponse response = TeamEventResponse.builder()
                    .eventType(eventType)
                    .teamId(teamId)
                    .teamName(team.getName())
                    .userId(targetUserId)
                    .userName(targetUser != null ? targetUser.getDisplayName() : "Unknown")
                    .build();

            for (TeamMember member : members) {
                messagingTemplate.convertAndSend("/sub/users/" + member.getUserId() + "/teams", response);
            }
        } catch (Exception e) {
            log.warn("Failed to broadcast team event: {}", eventType, e);
        }
    }

    /**
     * 팀 이벤트를 특정 사용자에게만 브로드캐스트
     */
    private void broadcastTeamEventToUser(Long teamId, String eventType, Long targetUserId) {
        try {
            Team team = teamRepository.findById(teamId).orElse(null);
            User targetUser = userRepository.findById(targetUserId).orElse(null);

            if (team == null) return;

            TeamEventResponse response = TeamEventResponse.builder()
                    .eventType(eventType)
                    .teamId(teamId)
                    .teamName(team.getName())
                    .userId(targetUserId)
                    .userName(targetUser != null ? targetUser.getDisplayName() : "Unknown")
                    .build();

            messagingTemplate.convertAndSend("/sub/users/" + targetUserId + "/teams", response);
        } catch (Exception e) {
            log.warn("Failed to broadcast team event to user {}: {}", targetUserId, eventType, e);
        }
    }

    private void validateTeamMember(Long teamId, Long userId) {
        if (!teamMemberRepository.existsByTeamIdAndUserId(teamId, userId)) {
            throw new CustomException(ErrorCode.TEAM_NOT_MEMBER);
        }
    }

    private void validateTeamLeader(Long teamId, Long userId) {
        TeamMember member = teamMemberRepository.findByTeamIdAndUserId(teamId, userId)
                .orElseThrow(() -> new CustomException(ErrorCode.TEAM_NOT_MEMBER));

        if (!member.isLeader()) {
            throw new CustomException(ErrorCode.TEAM_NOT_LEADER);
        }
    }

    private boolean isTeamLeader(Long teamId, Long userId) {
        return teamMemberRepository.findByTeamIdAndUserId(teamId, userId)
                .map(TeamMember::isLeader)
                .orElse(false);
    }
}
