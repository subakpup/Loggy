package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.IssueCreateRequest;
import com.c208.loggy.dto.request.IssueUpdateRequest;
import com.c208.loggy.dto.request.SubIssueCreateRequest;
import com.c208.loggy.entity.DecisionRecord;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.repository.BranchRepository;
import com.c208.loggy.repository.ChatRepository;
import com.c208.loggy.repository.DecisionRecordRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingMemberRepository;
import com.c208.loggy.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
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

    private Issue mockIssue(Long meetingId, Long maintainerId) {
        return Issue.builder()
                .meetingId(meetingId)
                .createdBy(maintainerId)
                .maintainer(maintainerId)
                .issueName("Issue")
                .issueDetail("Detail")
                .build();
    }
}
