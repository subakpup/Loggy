package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.InviteResponseRequest;
import com.c208.loggy.dto.request.LeaderDelegateRequest;
import com.c208.loggy.dto.request.TeamCreateRequest;
import com.c208.loggy.dto.request.TeamInviteRequest;
import com.c208.loggy.dto.request.TeamUpdateRequest;
import com.c208.loggy.dto.response.PageResponse;
import com.c208.loggy.dto.response.TeamDetailResponse;
import com.c208.loggy.dto.response.TeamInviteResponse;
import com.c208.loggy.dto.response.TeamListResponse;
import com.c208.loggy.dto.response.TeamMemberResponse;
import com.c208.loggy.dto.response.TeamResponse;
import com.c208.loggy.dto.response.UserSearchResponse;
import com.c208.loggy.entity.User;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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
    @Mock
    private SimpMessagingTemplate messagingTemplate;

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

    // 팀 생성: 정상 생성 및 리더 멤버 저장
    @Test
    void createTeam_Success_ReturnsResponse() {
        TeamCreateRequest request = new TeamCreateRequest();
        setField(request, "name", "Team");
        Team team = Team.builder().name("Team").build();
        setId(team, 1L);
        when(teamRepository.save(any(Team.class))).thenReturn(team);

        TeamResponse response = teamService.createTeam(1L, request);

        assertThat(response.getName()).isEqualTo("Team");
        verify(teamMemberRepository, times(1)).save(any(TeamMember.class));
    }

    // 내 팀 목록 조회: 정상 리스트 반환
    @Test
    void getMyTeams_Success_ReturnsList() {
        when(teamMemberRepository.findByUserId(1L))
                .thenReturn(List.of(teamMember(1L, 1L, TeamMemberRole.LEADER)));
        Team team = Team.builder().name("Team").build();
        setId(team, 1L);
        when(teamRepository.findById(1L)).thenReturn(Optional.of(team));
        when(teamMemberRepository.countByTeamId(1L)).thenReturn(2);

        List<TeamListResponse> responses = teamService.getMyTeams(1L);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getMemberCount()).isEqualTo(2);
    }

    // 팀 상세 조회: 멤버/리더 포함 반환
    @Test
    void getTeamDetail_Success_ReturnsDetail() {
        Team team = Team.builder().name("Team").build();
        setId(team, 1L);
        when(teamRepository.findById(1L)).thenReturn(Optional.of(team));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);
        when(teamMemberRepository.findByTeamId(1L)).thenReturn(List.of(
                teamMember(1L, 1L, TeamMemberRole.LEADER),
                teamMember(1L, 2L, TeamMemberRole.MEMBER)
        ));
        when(userRepository.findByIdIn(List.of(1L, 2L))).thenReturn(List.of(
                mockUser(1L),
                mockUser(2L)
        ));

        TeamDetailResponse response = teamService.getTeamDetail(1L, 1L);

        assertThat(response.getMembers()).hasSize(2);
        assertThat(response.getLeaderId()).isEqualTo(1L);
    }

    // 팀 수정: 리더가 이름 변경
    @Test
    void updateTeam_Success_UpdatesName() {
        TeamUpdateRequest request = new TeamUpdateRequest();
        setField(request, "name", "New");
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(teamMember(1L, 1L, TeamMemberRole.LEADER)));
        Team team = Team.builder().name("Old").build();
        setId(team, 1L);
        when(teamRepository.findById(1L)).thenReturn(Optional.of(team));

        TeamResponse response = teamService.updateTeam(1L, 1L, request);

        assertThat(response.getName()).isEqualTo("New");
    }

    // 팀 삭제: 리더가 삭제 처리
    @Test
    void deleteTeam_Success_DeletesTeam() {
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(teamMember(1L, 1L, TeamMemberRole.LEADER)));
        Team team = Team.builder().name("Team").build();
        setId(team, 1L);
        when(teamRepository.findById(1L)).thenReturn(Optional.of(team));
        when(teamMemberRepository.findByTeamId(1L)).thenReturn(List.of(
                teamMember(1L, 1L, TeamMemberRole.LEADER),
                teamMember(1L, 2L, TeamMemberRole.MEMBER)
        ));

        teamService.deleteTeam(1L, 1L);

        verify(teamRepository, times(1)).deleteById(1L);
    }

    // 팀 내 사용자 검색: 페이징 결과 반환
    @Test
    void searchUsers_Success_ReturnsPage() {
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);
        User user = mockUser(1L);
        when(userRepository.searchByKeyword(eq("key"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(user)));

        PageResponse<UserSearchResponse> response = teamService.searchUsers(1L, 1L, "key", Pageable.unpaged());

        assertThat(response.getContent()).hasSize(1);
    }

    // 팀 초대: 정상 초대 생성 및 알림
    @Test
    void inviteMember_Success_ReturnsResponse() {
        TeamInviteRequest request = new TeamInviteRequest();
        setField(request, "targetUserId", 2L);
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(mockUser(2L)));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 2L)).thenReturn(false);
        when(teamInviteRepository.existsByTeamIdAndTargetUserIdAndStatus(1L, 2L, InviteStatus.PENDING))
                .thenReturn(false);
        Team team = Team.builder().name("Team").build();
        setId(team, 1L);
        when(teamRepository.findById(1L)).thenReturn(Optional.of(team));
        when(userRepository.findById(1L)).thenReturn(Optional.of(mockUser(1L)));
        TeamInvite invite = teamInvite(1L, 1L, 2L, LocalDateTime.now().plusDays(7));
        setId(invite, 10L);
        when(teamInviteRepository.save(any(TeamInvite.class))).thenReturn(invite);

        TeamInviteResponse response = teamService.inviteMember(1L, 1L, request);

        assertThat(response.getTeamName()).isEqualTo("Team");
    }

    // 팀 초대 목록 조회: 정상 리스트 반환
    @Test
    void getTeamInvites_Success_ReturnsList() {
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);
        Team team = Team.builder().name("Team").build();
        setId(team, 1L);
        when(teamRepository.findById(1L)).thenReturn(Optional.of(team));
        TeamInvite invite = teamInvite(1L, 1L, 2L, LocalDateTime.now().plusDays(7));
        setId(invite, 10L);
        when(teamInviteRepository.findByTeamIdAndStatus(1L, InviteStatus.PENDING))
                .thenReturn(List.of(invite));
        when(userRepository.findById(1L)).thenReturn(Optional.of(mockUser(1L)));
        when(userRepository.findById(2L)).thenReturn(Optional.of(mockUser(2L)));

        List<TeamInviteResponse> responses = teamService.getTeamInvites(1L, 1L);

        assertThat(responses).hasSize(1);
    }

    // 팀 초대 응답: 수락 처리
    @Test
    void respondToInvite_Success_Accept() {
        InviteResponseRequest request = new InviteResponseRequest();
        setField(request, "accept", true);
        TeamInvite invite = teamInvite(1L, 2L, 1L, LocalDateTime.now().plusDays(7));
        setId(invite, 10L);
        when(teamInviteRepository.findById(10L)).thenReturn(Optional.of(invite));

        teamService.respondToInvite(10L, 1L, request);

        verify(teamMemberRepository, times(1)).save(any(TeamMember.class));
        assertThat(invite.getStatus()).isEqualTo(InviteStatus.ACCEPTED);
    }

    // 팀 초대 응답: 거절 처리
    @Test
    void respondToInvite_Success_Reject() {
        InviteResponseRequest request = new InviteResponseRequest();
        setField(request, "accept", false);
        TeamInvite invite = teamInvite(1L, 2L, 1L, LocalDateTime.now().plusDays(7));
        setId(invite, 10L);
        when(teamInviteRepository.findById(10L)).thenReturn(Optional.of(invite));

        teamService.respondToInvite(10L, 1L, request);

        assertThat(invite.getStatus()).isEqualTo(InviteStatus.REJECTED);
    }

    // 팀 초대 취소: 상태 CANCELED 반영
    @Test
    void cancelInvite_Success_Cancels() {
        TeamInvite invite = teamInvite(1L, 1L, 2L, LocalDateTime.now().plusDays(7));
        setId(invite, 10L);
        when(teamInviteRepository.findById(10L)).thenReturn(Optional.of(invite));

        teamService.cancelInvite(1L, 10L, 1L);

        assertThat(invite.getStatus()).isEqualTo(InviteStatus.CANCELED);
    }

    // 팀 멤버 조회: 정상 리스트 반환
    @Test
    void getTeamMembers_Success_ReturnsList() {
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);
        when(teamMemberRepository.findByTeamId(1L)).thenReturn(List.of(
                teamMember(1L, 1L, TeamMemberRole.LEADER),
                teamMember(1L, 2L, TeamMemberRole.MEMBER)
        ));
        when(userRepository.findByIdIn(List.of(1L, 2L))).thenReturn(List.of(
                mockUser(1L),
                mockUser(2L)
        ));

        List<TeamMemberResponse> responses = teamService.getTeamMembers(1L, 1L);

        assertThat(responses).hasSize(2);
    }

    // 팀 멤버 추방: 삭제 처리
    @Test
    void removeMember_Success_DeletesMember() {
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(teamMember(1L, 1L, TeamMemberRole.LEADER)));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 2L)).thenReturn(true);

        teamService.removeMember(1L, 1L, 2L);

        verify(teamMemberRepository, times(1)).deleteByTeamIdAndUserId(1L, 2L);
    }

    // 팀 탈퇴: 멤버 삭제 처리
    @Test
    void leaveTeam_Success_DeletesMember() {
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(teamMember(1L, 1L, TeamMemberRole.MEMBER)));

        teamService.leaveTeam(1L, 1L);

        verify(teamMemberRepository, times(1)).deleteByTeamIdAndUserId(1L, 1L);
    }

    // 리더 위임: 역할 변경 처리
    @Test
    void delegateLeader_Success_ChangesRoles() {
        LeaderDelegateRequest request = new LeaderDelegateRequest();
        setField(request, "newLeaderId", 2L);
        TeamMember currentLeader = teamMember(1L, 1L, TeamMemberRole.LEADER);
        TeamMember newLeader = teamMember(1L, 2L, TeamMemberRole.MEMBER);
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 1L)).thenReturn(Optional.of(currentLeader));
        when(teamMemberRepository.findByTeamIdAndUserId(1L, 2L)).thenReturn(Optional.of(newLeader));

        teamService.delegateLeader(1L, 1L, request);

        assertThat(currentLeader.getRole()).isEqualTo(TeamMemberRole.MEMBER);
        assertThat(newLeader.getRole()).isEqualTo(TeamMemberRole.LEADER);
    }

    // 내가 받은 초대 조회: 정상 리스트 반환
    @Test
    void getReceivedInvites_Success_ReturnsList() {
        TeamInvite invite = teamInvite(1L, 2L, 1L, LocalDateTime.now().plusDays(7));
        setId(invite, 10L);
        when(teamInviteRepository.findByTargetUserIdAndStatus(1L, InviteStatus.PENDING))
                .thenReturn(List.of(invite));
        Team team = Team.builder().name("Team").build();
        setId(team, 1L);
        when(teamRepository.findById(1L)).thenReturn(Optional.of(team));
        when(userRepository.findById(2L)).thenReturn(Optional.of(mockUser(2L)));
        when(userRepository.findById(1L)).thenReturn(Optional.of(mockUser(1L)));

        List<TeamInviteResponse> responses = teamService.getReceivedInvites(1L);

        assertThat(responses).hasSize(1);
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

    private User mockUser(Long id) {
        User user = User.builder()
                .email("user" + id + "@example.com")
                .passwordHash("hash")
                .displayName("user" + id)
                .build();
        setId(user, id);
        return user;
    }

    private static void setId(Object target, Long id) {
        try {
            Field field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to set id via reflection", e);
        }
    }

    private static void setField(Object target, String name, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to set field via reflection", e);
        }
    }
}
