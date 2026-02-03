package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.MeetingCreateRequest;
import com.c208.loggy.entity.meeting.Meeting;
import com.c208.loggy.entity.team.Team;
import com.c208.loggy.entity.team.TeamMember;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingMemberRepository;
import com.c208.loggy.repository.MeetingRepository;
import com.c208.loggy.repository.TeamMemberRepository;
import com.c208.loggy.repository.TeamRepository;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.TeamMemberRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MeetingServiceImplTest {

    @InjectMocks
    private MeetingServiceImpl meetingService;

    @Mock
    private MeetingRepository meetingRepository;
    @Mock
    private MeetingMemberRepository meetingMemberRepository;
    @Mock
    private TeamRepository teamRepository;
    @Mock
    private TeamMemberRepository teamMemberRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private IssueRepository issueRepository;
    @Mock
    private NotificationService notificationService;

    // 회의 생성: 팀이 없으면 TEAM_NOT_FOUND
    @Test
    void create_TeamNotFound_ThrowsException() {
        MeetingCreateRequest request = mock(MeetingCreateRequest.class);
        when(teamRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> meetingService.create(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_FOUND);
    }

    // 회의 생성: 팀 멤버가 아니면 TEAM_NOT_MEMBER
    @Test
    void create_NotTeamMember_ThrowsException() {
        MeetingCreateRequest request = mock(MeetingCreateRequest.class);
        when(teamRepository.findById(1L)).thenReturn(Optional.of(Team.builder().name("Team").build()));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> meetingService.create(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER);
    }

    // 회의 생성: 참여자가 팀 멤버가 아니면 TEAM_NOT_MEMBER
    @Test
    void create_ParticipantNotTeamMember_ThrowsException() {
        MeetingCreateRequest request = mock(MeetingCreateRequest.class);
        when(request.getParticipantIds()).thenReturn(List.of(1L, 2L));
        when(teamRepository.findById(1L)).thenReturn(Optional.of(Team.builder().name("Team").build()));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);
        when(teamMemberRepository.findByTeamId(1L)).thenReturn(
                List.of(TeamMember.builder().teamId(1L).userId(1L).role(TeamMemberRole.LEADER).build()));

        assertThatThrownBy(() -> meetingService.create(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER);
    }

    // 회의 목록 조회: 팀 멤버가 아니면 TEAM_NOT_MEMBER
    @Test
    void findByTeamId_NotMember_ThrowsException() {
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> meetingService.findByTeamId(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER);
    }

    // 회의 상세 조회: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void findById_NotMember_ThrowsException() {
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> meetingService.findById(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 회의 상세 조회: 회의가 없으면 MEETING_NOT_FOUND
    @Test
    void findById_NotFound_ThrowsException() {
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(meetingRepository.findByIdWithMembers(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> meetingService.findById(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_FOUND);
    }

    // 회의 입장: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void join_NotMember_ThrowsException() {
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> meetingService.join(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 회의 시작: 오너가 아니면 MEETING_NOT_OWNER
    @Test
    void start_NotOwner_ThrowsException() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(2L).name("Meet").build();
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));

        assertThatThrownBy(() -> meetingService.start(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_OWNER);
    }

    // 회의 시작: CREATED가 아니면 MEETING_ALREADY_STARTED
    @Test
    void start_AlreadyStarted_ThrowsException() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("Meet").build();
        meeting.start();
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));

        assertThatThrownBy(() -> meetingService.start(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_ALREADY_STARTED);
    }

    // 회의 종료: 시작 전이면 MEETING_NOT_STARTED
    @Test
    void end_NotStarted_ThrowsException() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("Meet").build();
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));

        assertThatThrownBy(() -> meetingService.end(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_STARTED);
    }

    // 회의 종료: 이미 종료면 MEETING_ALREADY_FINISHED
    @Test
    void end_AlreadyFinished_ThrowsException() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("Meet").build();
        meeting.start();
        meeting.end();
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));

        assertThatThrownBy(() -> meetingService.end(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_ALREADY_FINISHED);
    }

    // 회의 상태 조회: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void getStatus_NotMember_ThrowsException() {
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> meetingService.getStatus(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 회의 멤버 조회: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void getMembers_NotMember_ThrowsException() {
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> meetingService.getMembers(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

}
