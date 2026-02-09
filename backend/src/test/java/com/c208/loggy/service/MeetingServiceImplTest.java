package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.MeetingCreateRequest;
import com.c208.loggy.dto.request.NotificationCreateCommand;
import com.c208.loggy.dto.response.MeetingDetailResponse;
import com.c208.loggy.dto.response.MeetingListResponse;
import com.c208.loggy.dto.response.MeetingMemberResponse;
import com.c208.loggy.dto.response.MeetingResponse;
import com.c208.loggy.dto.response.MeetingStatusResponse;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.meeting.Meeting;
import com.c208.loggy.entity.meeting.MeetingMember;
import com.c208.loggy.entity.team.Team;
import com.c208.loggy.entity.team.TeamMember;
import com.c208.loggy.repository.BranchRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingMemberRepository;
import com.c208.loggy.repository.MeetingRepository;
import com.c208.loggy.repository.TeamMemberRepository;
import com.c208.loggy.repository.TeamRepository;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.IssueStatus;
import com.c208.loggy.type.MeetingMemberRole;
import com.c208.loggy.type.MeetingStatus;
import com.c208.loggy.type.TeamMemberRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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
    private BranchRepository branchRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private ChatService chatService;
    @Mock
    private SimpMessagingTemplate messagingTemplate;
    @Mock
    private ChatRedisService chatRedisService;

    @BeforeEach
    void setUp() {
        lenient().when(issueRepository.findByMeetingIdOrderByCreatedAtAsc(anyLong())).thenReturn(List.of());
        lenient().when(branchRepository.findByIssueIdIn(any())).thenReturn(List.of());
    }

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

    // 회의 생성: 정상 생성 및 참여자 초대 알림
    @Test
    void create_Success_ReturnsResponseAndSendsInvites() {
        MeetingCreateRequest request = mock(MeetingCreateRequest.class);
        when(request.getName()).thenReturn("Meet");
        when(request.getParticipantIds()).thenReturn(List.of(1L, 2L));
        when(teamRepository.findById(1L)).thenReturn(Optional.of(Team.builder().name("Team").build()));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);
        when(teamMemberRepository.findByTeamId(1L)).thenReturn(List.of(
                TeamMember.builder().teamId(1L).userId(1L).role(TeamMemberRole.LEADER).build(),
                TeamMember.builder().teamId(1L).userId(2L).role(TeamMemberRole.MEMBER).build()
        ));
        when(meetingRepository.save(any(Meeting.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MeetingResponse response = meetingService.create(1L, 1L, request);

        assertThat(response.getName()).isEqualTo("Meet");
        assertThat(response.getStatus()).isEqualTo(MeetingStatus.CREATED.name());
        verify(meetingMemberRepository, times(2)).save(any(MeetingMember.class));
        verify(notificationService, times(1)).create(any(NotificationCreateCommand.class));
    }

    // 팀 회의 목록 조회: 정상 리스트 반환
    @Test
    void findByTeamId_Success_ReturnsList() {
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);

        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("Meet").build();
        setId(meeting, 1L);
        when(meetingRepository.findByTeamIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(meeting));
        when(meetingMemberRepository.findByUserId(1L)).thenReturn(List.of(
                MeetingMember.builder().meetingId(1L).userId(1L).role(MeetingMemberRole.MEMBER).build()
        ));

        MeetingMemberRepository.MeetingMemberCountView view = mock(MeetingMemberRepository.MeetingMemberCountView.class);
        when(view.getMeetingId()).thenReturn(1L);
        when(view.getMemberCount()).thenReturn(2L);
        when(meetingMemberRepository.countByMeetingIdIn(List.of(1L))).thenReturn(List.of(view));

        List<MeetingListResponse> result = meetingService.findByTeamId(1L, 1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getParticipantCount()).isEqualTo(2);
    }

    // 회의 상세 조회: 멤버 포함 반환
    @Test
    void findById_Success_ReturnsDetail() {
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);

        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("Meet").build();
        setId(meeting, 1L);
        meeting.addMember(MeetingMember.builder().meetingId(1L).userId(1L).role(MeetingMemberRole.OWNER).build());
        meeting.addMember(MeetingMember.builder().meetingId(1L).userId(2L).role(MeetingMemberRole.MEMBER).build());

        when(meetingRepository.findByIdWithMembers(1L)).thenReturn(Optional.of(meeting));
        when(userRepository.findByIdIn(List.of(1L, 2L))).thenReturn(List.of(
                buildUser(1L, "Owner"),
                buildUser(2L, "Member")
        ));

        MeetingDetailResponse response = meetingService.findById(1L, 1L);

        assertThat(response.getMembers()).hasSize(2);
        assertThat(response.getMembers().get(0).getDisplayName()).isEqualTo("Owner");
    }

    // 회의 입장: 멤버 검증 통과
    @Test
    void join_Success_AllowsAccess() {
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);

        assertThatCode(() -> meetingService.join(1L, 1L)).doesNotThrowAnyException();
    }

    // 회의 시작: 상태 STARTED 및 알림 발송
    @Test
    void start_Success_UpdatesStatusAndNotifies() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("Meet").build();
        setId(meeting, 1L);
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));
        when(meetingMemberRepository.findByMeetingId(1L)).thenReturn(List.of(
                MeetingMember.builder().meetingId(1L).userId(1L).role(MeetingMemberRole.OWNER).build(),
                MeetingMember.builder().meetingId(1L).userId(2L).role(MeetingMemberRole.MEMBER).build()
        ));

        meetingService.start(1L, 1L);

        assertThat(meeting.getStatus()).isEqualTo(MeetingStatus.STARTED);
        assertThat(meeting.getStartedAt()).isNotNull();
        verify(notificationService, times(1)).create(any(NotificationCreateCommand.class));
    }

    // 회의 종료: 상태 FINISHED 반영
    @Test
    void end_Success_UpdatesStatus() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("Meet").build();
        meeting.start();
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));

        MeetingResponse response = meetingService.end(1L, 1L);

        assertThat(meeting.getStatus()).isEqualTo(MeetingStatus.FINISHED);
        assertThat(response.getStatus()).isEqualTo(MeetingStatus.FINISHED.name());
    }

    // 회의 상태 조회: 이슈 카운트 반환
    @Test
    void getStatus_Success_ReturnsCounts() {
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(issueRepository.countByMeetingIdAndStatus(1L, IssueStatus.OPEN)).thenReturn(2);
        when(issueRepository.countByMeetingIdAndStatus(1L, IssueStatus.IN_REVIEW)).thenReturn(1);
        when(issueRepository.countByMeetingIdAndStatus(1L, IssueStatus.CLOSED)).thenReturn(3);

        MeetingStatusResponse response = meetingService.getStatus(1L, 1L);

        assertThat(response.getOpenIssues()).isEqualTo(2);
        assertThat(response.getInReviewIssues()).isEqualTo(1);
        assertThat(response.getClosedIssues()).isEqualTo(3);
    }

    // 회의 멤버 조회: 정상 리스트 반환
    @Test
    void getMembers_Success_ReturnsMemberInfo() {
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(meetingMemberRepository.findByMeetingId(1L)).thenReturn(List.of(
                MeetingMember.builder().meetingId(1L).userId(1L).role(MeetingMemberRole.OWNER).build(),
                MeetingMember.builder().meetingId(1L).userId(2L).role(MeetingMemberRole.MEMBER).build()
        ));
        when(userRepository.findByIdIn(List.of(1L, 2L))).thenReturn(List.of(
                buildUser(1L, "Owner"),
                buildUser(2L, "Member")
        ));

        List<MeetingMemberResponse> members = meetingService.getMembers(1L, 1L);

        assertThat(members).hasSize(2);
        assertThat(members.get(0).getDisplayName()).isEqualTo("Owner");
    }

    private static User buildUser(Long id, String name) {
        User user = User.builder()
                .email("user" + id + "@test.com")
                .passwordHash("pw")
                .displayName(name)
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

}
