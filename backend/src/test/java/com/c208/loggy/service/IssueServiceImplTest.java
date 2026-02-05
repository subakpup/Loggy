package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.IssueCreateRequest;
import com.c208.loggy.dto.request.IssueUpdateRequest;
import com.c208.loggy.dto.request.NotificationCreateCommand;
import com.c208.loggy.dto.request.SubIssueCreateRequest;
import com.c208.loggy.dto.response.IssueDetailResponse;
import com.c208.loggy.dto.response.IssueListResponse;
import com.c208.loggy.dto.response.IssueResponse;
import com.c208.loggy.dto.response.SubIssueResponse;
import com.c208.loggy.entity.Chat;
import com.c208.loggy.entity.DecisionRecord;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.entity.meeting.MeetingMember;
import com.c208.loggy.repository.BranchRepository;
import com.c208.loggy.repository.ChatRepository;
import com.c208.loggy.repository.DecisionRecordRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingMemberRepository;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.ChatScopeType;
import com.c208.loggy.type.ChatType;
import com.c208.loggy.type.IssueStatus;
import com.c208.loggy.type.MeetingMemberRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IssueServiceImplTest {

    @InjectMocks
    private IssueServiceImpl issueService;

    @Mock
    private DecisionRecordRepository decisionRecordRepository;
    @Mock
    private IssueRepository issueRepository;
    @Mock
    private MeetingMemberRepository meetingMemberRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BranchRepository branchRepository;
    @Mock
    private ChatRepository chatRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private SimpMessagingTemplate messagingTemplate;

    // 결정문 조회: 안건이 없으면 ISSUE_NOT_FOUND
    @Test
    void getDecisionRecord_IssueNotFound_ThrowsException() {
        when(issueRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> issueService.getDecisionRecord(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_FOUND);
    }

    // 결정문 조회: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void getDecisionRecord_NotMember_ThrowsException() {
        Issue issue = mockIssue(1L, 1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> issueService.getDecisionRecord(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 결정문 조회: 결정문이 없으면 ISSUE_RECORD_NOT_FOUND
    @Test
    void getDecisionRecord_RecordNotFound_ThrowsException() {
        Issue issue = mockIssue(1L, 1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(decisionRecordRepository.findByIssueId(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> issueService.getDecisionRecord(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_RECORD_NOT_FOUND);
    }

    // 결정문 조회: 결정권자 사용자 정보가 없으면 USER_NOT_FOUND
    @Test
    void getDecisionRecord_UserNotFound_ThrowsException() {
        Issue issue = mockIssue(1L, 1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(decisionRecordRepository.findByIssueId(1L)).thenReturn(Optional.of(new DecisionRecord()));
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> issueService.getDecisionRecord(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // 안건 생성: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void create_NotMember_ThrowsException() {
        IssueCreateRequest request = mock(IssueCreateRequest.class);
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> issueService.create(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 안건 목록 조회: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void findByMeetingId_NotMember_ThrowsException() {
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> issueService.findByMeetingId(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 안건 상세 조회: 안건이 없으면 ISSUE_NOT_FOUND
    @Test
    void findById_IssueNotFound_ThrowsException() {
        when(issueRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> issueService.findById(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_FOUND);
    }

    // 안건 상세 조회: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void findById_NotMember_ThrowsException() {
        Issue issue = mockIssue(1L, 1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> issueService.findById(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 하위 안건 생성: 상위 안건이 없으면 ISSUE_PARENT_NOT_FOUND
    @Test
    void createSubIssue_ParentNotFound_ThrowsException() {
        SubIssueCreateRequest request = mock(SubIssueCreateRequest.class);
        when(issueRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> issueService.createSubIssue(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_PARENT_NOT_FOUND);
    }

    // 하위 안건 생성: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void createSubIssue_NotMember_ThrowsException() {
        Issue issue = mockIssue(1L, 1L);
        SubIssueCreateRequest request = mock(SubIssueCreateRequest.class);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> issueService.createSubIssue(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 안건 수정: 안건이 없으면 ISSUE_NOT_FOUND
    @Test
    void update_IssueNotFound_ThrowsException() {
        IssueUpdateRequest request = mock(IssueUpdateRequest.class);
        when(issueRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> issueService.update(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_FOUND);
    }

    // 안건 수정: 결정권자가 아니면 ISSUE_NOT_MAINTAINER
    @Test
    void update_NotMaintainer_ThrowsException() {
        Issue issue = mockIssue(1L, 2L);
        IssueUpdateRequest request = mock(IssueUpdateRequest.class);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));

        assertThatThrownBy(() -> issueService.update(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_MAINTAINER);
    }

    // 안건 수정: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void update_NotMember_ThrowsException() {
        Issue issue = mockIssue(1L, 1L);
        IssueUpdateRequest request = mock(IssueUpdateRequest.class);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> issueService.update(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 안건 재오픈: 안건이 없으면 ISSUE_NOT_FOUND
    @Test
    void reopen_IssueNotFound_ThrowsException() {
        when(issueRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> issueService.reopen(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_FOUND);
    }

    // 안건 재오픈: 결정권자가 아니면 ISSUE_NOT_MAINTAINER
    @Test
    void reopen_NotMaintainer_ThrowsException() {
        Issue issue = mockIssue(1L, 2L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));

        assertThatThrownBy(() -> issueService.reopen(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_MAINTAINER);
    }

    // 안건 재오픈: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void reopen_NotMember_ThrowsException() {
        Issue issue = mockIssue(1L, 1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> issueService.reopen(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 안건 재오픈: CLOSED 상태가 아니면 ISSUE_NOT_CLOSED
    @Test
    void reopen_NotClosed_ThrowsException() {
        Issue issue = mockIssue(1L, 1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);

        assertThatThrownBy(() -> issueService.reopen(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_CLOSED);
    }

    // 이슈 생성: 정상 저장 및 응답 반환
    @Test
    void create_Success_ReturnsResponse() {
        IssueCreateRequest request = mock(IssueCreateRequest.class);
        when(request.getName()).thenReturn("Issue");
        when(request.getDetail()).thenReturn("Detail");
        when(request.getMaintainerId()).thenReturn(null);
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(issueRepository.save(any(Issue.class))).thenAnswer(invocation -> invocation.getArgument(0));

        IssueResponse response = issueService.create(1L, 1L, request);

        assertThat(response.getName()).isEqualTo("Issue");
        assertThat(response.getStatus()).isEqualTo(IssueStatus.OPEN.name());
    }

    // 회의 이슈 목록 조회: 트리 구조 반환
    @Test
    void findByMeetingId_Success_ReturnsTree() {
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);

        Issue parent = Issue.builder()
                .meetingId(1L)
                .createdBy(1L)
                .maintainer(1L)
                .issueName("Parent")
                .issueDetail("Detail")
                .build();
        setId(parent, 10L);

        Issue child = Issue.builder()
                .meetingId(1L)
                .createdBy(1L)
                .maintainer(1L)
                .parentIssue(10L)
                .issueName("Child")
                .issueDetail("Detail")
                .build();
        setId(child, 11L);

        when(issueRepository.findByMeetingIdOrderByCreatedAtAsc(1L)).thenReturn(List.of(parent, child));

        List<IssueListResponse> result = issueService.findByMeetingId(1L, 1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSubIssues()).hasSize(1);
    }

    // 이슈 상세 조회: 정상 상세 반환
    @Test
    void findById_Success_ReturnsDetail() {
        Issue issue = mockIssue(1L, 1L);
        setId(issue, 1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(issueRepository.findByMeetingIdOrderByCreatedAtAsc(1L)).thenReturn(List.of(issue));

        User user = buildUser(1L, "User1");
        when(userRepository.findByIdIn(List.of(1L, 1L))).thenReturn(List.of(user));

        Branch branch = Branch.builder()
                .issueId(1L)
                .createdBy(1L)
                .name("feature")
                .description("desc")
                .build();
        setId(branch, 5L);
        when(branchRepository.findByIssueIdOrderByCreatedAtAsc(1L)).thenReturn(List.of(branch));

        Chat chat = Chat.builder()
                .scopeType(ChatScopeType.BRANCH)
                .scopeId(5L)
                .userId(1L)
                .chatType(ChatType.QUESTION)
                .content("commit")
                .seq(1L)
                .sendAt(LocalDateTime.now())
                .build();
        when(chatRepository.findByScopeTypeAndScopeIdOrderBySeqAsc(ChatScopeType.BRANCH, 5L)).thenReturn(List.of(chat));

        IssueDetailResponse response = issueService.findById(1L, 1L);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getBranches()).hasSize(1);
        assertThat(response.getSubIssues()).isEmpty();
    }

    // 하위 이슈 생성: 정상 저장 및 응답
    @Test
    void createSubIssue_Success_ReturnsResponse() {
        Issue parent = mockIssue(1L, 1L);
        setId(parent, 1L);
        SubIssueCreateRequest request = mock(SubIssueCreateRequest.class);
        when(request.getName()).thenReturn("Sub");
        when(request.getDetail()).thenReturn("Detail");
        when(issueRepository.findById(1L)).thenReturn(Optional.of(parent));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(issueRepository.save(any(Issue.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SubIssueResponse response = issueService.createSubIssue(1L, 1L, request);

        assertThat(response.getName()).isEqualTo("Sub");
        assertThat(response.getStatus()).isEqualTo(IssueStatus.OPEN.name());
    }

    // 이슈 재오픈: 상태 변경 및 알림 발송
    @Test
    void reopen_Success_ChangesStatusAndNotifies() {
        Issue issue = mockIssue(1L, 1L);
        issue.close();
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(meetingMemberRepository.findByMeetingId(1L)).thenReturn(List.of(
                MeetingMember.builder().meetingId(1L).userId(1L).role(MeetingMemberRole.OWNER).build(),
                MeetingMember.builder().meetingId(1L).userId(2L).role(MeetingMemberRole.MEMBER).build()
        ));

        issueService.reopen(1L, 1L);

        assertThat(issue.getStatus()).isEqualTo(IssueStatus.OPEN);
        verify(notificationService, times(1)).create(any(NotificationCreateCommand.class));
    }

    private Issue mockIssue(Long meetingId, Long maintainerId) {
        return Issue.builder()
                .meetingId(meetingId)
                .createdBy(maintainerId)
                .maintainer(maintainerId)
                .issueName("Issue")
                .issueDetail("Detail")
                .build();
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
