package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.InviteResponseRequest;
import com.c208.loggy.dto.request.LeaderDelegateRequest;
import com.c208.loggy.dto.request.TeamInviteRequest;
import com.c208.loggy.dto.request.TeamUpdateRequest;
import com.c208.loggy.entity.team.Team;
import com.c208.loggy.entity.team.TeamInvite;
import com.c208.loggy.entity.team.TeamMember;
import com.c208.loggy.repository.TeamInviteRepository;
import com.c208.loggy.repository.TeamMemberRepository;
import com.c208.loggy.repository.TeamRepository;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.InviteStatus;
import com.c208.loggy.type.TeamMemberRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeamServiceTest {

    @InjectMocks
    private TeamService teamService;

    @Mock
    private TeamRepository teamRepository;
    @Mock
    private TeamMemberRepository teamMemberRepository;
    @Mock
    private TeamInviteRepository teamInviteRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;

    // 내 팀 목록 조회: 팀이 없으면 TEAM_NOT_FOUND
    @Test
    void getMyTeams_TeamNotFound_ThrowsException() {
        when(teamMemberRepository.findByUserId(1L))
                .thenReturn(List.of(teamMember(1L, 1L, TeamMemberRole.MEMBER)));
        when(teamRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamService.getMyTeams(1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_FOUND);
    }

    // 팀 상세 조회: 팀이 없으면 TEAM_NOT_FOUND
    @Test
    void getTeamDetail_TeamNotFound_ThrowsException() {
        when(teamRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamService.getTeamDetail(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_FOUND);
    }

    // 팀 상세 조회: 팀 멤버가 아니면 TEAM_NOT_MEMBER
    @Test
    void getTeamDetail_NotMember_ThrowsException() {
        when(teamRepository.findById(1L)).thenReturn(Optional.of(Team.builder().name("Team").build()));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> teamService.getTeamDetail(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER);
    }

    // 팀 정보 수정: 팀 멤버가 아니면 TEAM_NOT_MEMBER
    @Test
    void updateTeam_NotMember_ThrowsException() {
        TeamUpdateRequest request = mock(TeamUpdateRequest.class);
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamService.updateTeam(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER);
    }

    // 팀 정보 수정: 리더가 아니면 TEAM_NOT_LEADER
    @Test
    void updateTeam_NotLeader_ThrowsException() {
        TeamUpdateRequest request = mock(TeamUpdateRequest.class);
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(teamMember(1L, 1L, TeamMemberRole.MEMBER)));

        assertThatThrownBy(() -> teamService.updateTeam(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_LEADER);
    }

    // 팀 삭제: 리더가 아니면 TEAM_NOT_LEADER
    @Test
    void deleteTeam_NotLeader_ThrowsException() {
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(teamMember(1L, 1L, TeamMemberRole.MEMBER)));

        assertThatThrownBy(() -> teamService.deleteTeam(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_LEADER);
    }

    // 사용자 검색: 팀 멤버가 아니면 TEAM_NOT_MEMBER
    @Test
    void searchUsers_NotMember_ThrowsException() {
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> teamService.searchUsers(1L, 1L, "key", Pageable.unpaged()))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER);
    }

    // 팀원 초대: 팀 멤버가 아니면 TEAM_NOT_MEMBER
    @Test
    void inviteMember_NotMember_ThrowsException() {
        TeamInviteRequest request = mock(TeamInviteRequest.class);
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> teamService.inviteMember(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER);
    }

    // 팀원 초대: 대상 유저가 없으면 USER_NOT_FOUND
    @Test
    void inviteMember_TargetNotFound_ThrowsException() {
        TeamInviteRequest request = mock(TeamInviteRequest.class);
        when(request.getTargetUserId()).thenReturn(2L);
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamService.inviteMember(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // 팀원 초대: 이미 멤버면 TEAM_ALREADY_MEMBER
    @Test
    void inviteMember_AlreadyMember_ThrowsException() {
        TeamInviteRequest request = mock(TeamInviteRequest.class);
        when(request.getTargetUserId()).thenReturn(2L);
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(mockUser()));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> teamService.inviteMember(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_ALREADY_MEMBER);
    }

    // 팀원 초대: 이미 PENDING 초대가 있으면 INVITE_ALREADY_EXISTS
    @Test
    void inviteMember_InviteAlreadyExists_ThrowsException() {
        TeamInviteRequest request = mock(TeamInviteRequest.class);
        when(request.getTargetUserId()).thenReturn(2L);
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(mockUser()));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 2L)).thenReturn(false);
        when(teamInviteRepository.existsByTeamIdAndTargetUserIdAndStatus(1L, 2L, InviteStatus.PENDING))
                .thenReturn(true);

        assertThatThrownBy(() -> teamService.inviteMember(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVITE_ALREADY_EXISTS);
    }

    // 팀 초대 목록 조회: 팀 멤버가 아니면 TEAM_NOT_MEMBER
    @Test
    void getTeamInvites_NotMember_ThrowsException() {
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> teamService.getTeamInvites(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER);
    }

    // 초대 응답: 초대가 없으면 INVITE_NOT_FOUND
    @Test
    void respondToInvite_NotFound_ThrowsException() {
        InviteResponseRequest request = mock(InviteResponseRequest.class);
        when(teamInviteRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamService.respondToInvite(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVITE_NOT_FOUND);
    }

    // 초대 응답: 대상자가 아니면 INVITE_NOT_TARGET_USER
    @Test
    void respondToInvite_NotTargetUser_ThrowsException() {
        InviteResponseRequest request = mock(InviteResponseRequest.class);
        TeamInvite invite = teamInvite(1L, 2L, 3L, LocalDateTime.now().plusDays(1));
        when(teamInviteRepository.findById(1L)).thenReturn(Optional.of(invite));

        assertThatThrownBy(() -> teamService.respondToInvite(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVITE_NOT_TARGET_USER);
    }

    // 초대 응답: 이미 응답한 초대면 INVITE_ALREADY_RESPONDED
    @Test
    void respondToInvite_AlreadyResponded_ThrowsException() {
        InviteResponseRequest request = mock(InviteResponseRequest.class);
        TeamInvite invite = teamInvite(1L, 2L, 1L, LocalDateTime.now().plusDays(1));
        invite.accept();
        when(teamInviteRepository.findById(1L)).thenReturn(Optional.of(invite));

        assertThatThrownBy(() -> teamService.respondToInvite(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVITE_ALREADY_RESPONDED);
    }

    // 초대 응답: 만료된 초대면 INVITE_EXPIRED
    @Test
    void respondToInvite_Expired_ThrowsException() {
        InviteResponseRequest request = mock(InviteResponseRequest.class);
        TeamInvite invite = teamInvite(1L, 2L, 1L, LocalDateTime.now().minusDays(1));
        when(teamInviteRepository.findById(1L)).thenReturn(Optional.of(invite));

        assertThatThrownBy(() -> teamService.respondToInvite(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVITE_EXPIRED);
    }

    // 초대 취소: 초대가 없으면 INVITE_NOT_FOUND
    @Test
    void cancelInvite_NotFound_ThrowsException() {
        when(teamInviteRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamService.cancelInvite(1L, 1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVITE_NOT_FOUND);
    }

    // 초대 취소: 권한이 없으면 INVITE_NOT_INVITER
    @Test
    void cancelInvite_NotInviter_ThrowsException() {
        TeamInvite invite = teamInvite(1L, 2L, 3L, LocalDateTime.now().plusDays(1));
        when(teamInviteRepository.findById(1L)).thenReturn(Optional.of(invite));
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamService.cancelInvite(1L, 1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVITE_NOT_INVITER);
    }

    // 팀원 목록 조회: 팀 멤버가 아니면 TEAM_NOT_MEMBER
    @Test
    void getTeamMembers_NotMember_ThrowsException() {
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> teamService.getTeamMembers(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER);
    }

    // 팀원 추방: 리더가 아니면 TEAM_NOT_LEADER
    @Test
    void removeMember_NotLeader_ThrowsException() {
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(teamMember(1L, 1L, TeamMemberRole.MEMBER)));

        assertThatThrownBy(() -> teamService.removeMember(1L, 1L, 2L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_LEADER);
    }

    // 팀원 추방: 자기 자신 추방이면 TEAM_CANNOT_REMOVE_SELF
    @Test
    void removeMember_RemoveSelf_ThrowsException() {
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(teamMember(1L, 1L, TeamMemberRole.LEADER)));

        assertThatThrownBy(() -> teamService.removeMember(1L, 1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_CANNOT_REMOVE_SELF);
    }

    // 팀원 추방: 대상이 팀 멤버가 아니면 TEAM_NOT_MEMBER
    @Test
    void removeMember_TargetNotMember_ThrowsException() {
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(teamMember(1L, 1L, TeamMemberRole.LEADER)));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 2L)).thenReturn(false);

        assertThatThrownBy(() -> teamService.removeMember(1L, 1L, 2L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER);
    }

    // 팀 나가기: 팀 멤버가 아니면 TEAM_NOT_MEMBER
    @Test
    void leaveTeam_NotMember_ThrowsException() {
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamService.leaveTeam(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER);
    }

    // 팀 나가기: 리더면 TEAM_LEADER_CANNOT_LEAVE
    @Test
    void leaveTeam_LeaderCannotLeave_ThrowsException() {
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(teamMember(1L, 1L, TeamMemberRole.LEADER)));

        assertThatThrownBy(() -> teamService.leaveTeam(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_LEADER_CANNOT_LEAVE);
    }

    // 리더 위임: 새 리더가 팀 멤버가 아니면 TEAM_NOT_MEMBER
    @Test
    void delegateLeader_NewLeaderNotMember_ThrowsException() {
        LeaderDelegateRequest request = mock(LeaderDelegateRequest.class);
        when(request.getNewLeaderId()).thenReturn(2L);
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(teamMember(1L, 1L, TeamMemberRole.LEADER)));
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamService.delegateLeader(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER);
    }

    private TeamMember teamMember(Long teamId, Long userId, TeamMemberRole role) {
        return TeamMember.builder()
                .teamId(teamId)
                .userId(userId)
                .role(role)
                .build();
    }

    private TeamInvite teamInvite(Long teamId, Long inviterId, Long targetId, LocalDateTime expiresAt) {
        return TeamInvite.builder()
                .teamId(teamId)
                .inviterUserId(inviterId)
                .targetUserId(targetId)
                .expiresAt(expiresAt)
                .build();
    }

    private com.c208.loggy.entity.User mockUser() {
        return com.c208.loggy.entity.User.builder()
                .email("test@example.com")
                .passwordHash("hash")
                .displayName("user")
                .build();
    }
}
