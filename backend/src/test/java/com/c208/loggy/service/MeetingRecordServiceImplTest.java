package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.MeetingRecordRequest;
import com.c208.loggy.dto.response.MeetingRecordDraftResponse;
import com.c208.loggy.entity.DecisionRecord;
import com.c208.loggy.entity.MeetingRecords;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.entity.meeting.Meeting;
import com.c208.loggy.entity.meeting.MeetingMember;
import com.c208.loggy.repository.DecisionRecordRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingMemberRepository;
import com.c208.loggy.repository.MeetingRecordRepository;
import com.c208.loggy.repository.MeetingRepository;
import com.c208.loggy.repository.TeamMemberRepository;
import com.c208.loggy.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MeetingRecordServiceImplTest {

    @InjectMocks
    private MeetingRecordServiceImpl meetingRecordService;

    @Mock
    private MeetingRecordRepository meetingRecordRepository;
    @Mock
    private MeetingRepository meetingRepository;
    @Mock
    private MeetingMemberRepository meetingMemberRepository;
    @Mock
    private IssueRepository issueRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DecisionRecordRepository decisionRecordRepository;
    @Mock
    private TeamMemberRepository teamMemberRepository;

    // 회의록 초안 조회: 회의가 없으면 MEETING_NOT_FOUND
    @Test
    void getDraft_MeetingNotFound_ThrowsException() {
        when(meetingRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> meetingRecordService.getDraft(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_FOUND);
    }

    // 회의록 초안 조회: 회의가 종료되지 않았으면 MEETING_NOT_FINISHED
    @Test
    void getDraft_NotFinished_ThrowsException() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("M").build();
        when(meetingRepository.existsById(1L)).thenReturn(true);
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));

        assertThatThrownBy(() -> meetingRecordService.getDraft(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_FINISHED);
    }

    // 회의록 초안 조회: 회의 소유자가 아니면 MEETING_NOT_OWNER
    @Test
    void getDraft_NotOwner_ThrowsException() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(2L).name("M").build();
        meeting.start();
        meeting.end();
        when(meetingRepository.existsById(1L)).thenReturn(true);
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));

        assertThatThrownBy(() -> meetingRecordService.getDraft(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_OWNER);
    }

    // 회의록 초안 조회: 회의 기록자 유저가 없으면 USER_NOT_FOUND
    @Test
    void getDraft_UserNotFound_ThrowsException() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("M").build();
        meeting.start();
        meeting.end();
        when(meetingRepository.existsById(1L)).thenReturn(true);
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));
        when(meetingMemberRepository.findByMeetingId(1L)).thenReturn(List.of());
        when(issueRepository.findByMeetingIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());
        when(decisionRecordRepository.findAllByIssueIdIn(List.of())).thenReturn(List.of());
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> meetingRecordService.getDraft(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // 회의록 초안 조회: 결정문이 없으면 ISSUE_RECORD_NOT_FOUND
    @Test
    void getDraft_DecisionRecordNotFound_ThrowsException() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("M").build();
        meeting.start();
        meeting.end();
        Issue issue = Issue.builder()
                .meetingId(1L)
                .createdBy(1L)
                .maintainer(1L)
                .issueName("Issue")
                .issueDetail("Detail")
                .build();
        issue.close();
        when(meetingRepository.existsById(1L)).thenReturn(true);
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));
        when(meetingMemberRepository.findByMeetingId(1L)).thenReturn(List.of());
        when(issueRepository.findByMeetingIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(issue));
        when(decisionRecordRepository.findAllByIssueIdIn(org.mockito.ArgumentMatchers.anyList()))
                .thenReturn(List.of());
        when(userRepository.findById(1L)).thenReturn(Optional.of(mockUser(1L)));

        assertThatThrownBy(() -> meetingRecordService.getDraft(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_RECORD_NOT_FOUND);
    }

    // 회의록 초안 조회: 마크다운 내용 반환
    @Test
    void getDraft_Success_ReturnsMarkdown() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("M").build();
        meeting.start();
        meeting.end();
        Issue closedIssue = Issue.builder()
                .meetingId(1L)
                .createdBy(1L)
                .maintainer(1L)
                .issueName("Issue")
                .issueDetail("Detail")
                .build();
        closedIssue.close();
        setField(closedIssue, "id", 1L);
        Issue openIssue = Issue.builder()
                .meetingId(1L)
                .createdBy(1L)
                .maintainer(1L)
                .issueName("Open")
                .issueDetail("Detail")
                .build();
        DecisionRecord record = new DecisionRecord();
        record.setIssueId(1L);
        record.setIssueRoute("main");
        record.setIssueMaintainer("owner");
        record.setAcceptedBranches(new String[]{"branch"});
        record.setTodos(new String[]{"todo"});
        record.setPrReason(new String[]{"reason"});
        record.setAiCommitSummary("summary");
        when(meetingRepository.existsById(1L)).thenReturn(true);
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));
        when(meetingMemberRepository.findByMeetingId(1L))
                .thenReturn(List.of(MeetingMember.builder().meetingId(1L).userId(1L).build()));
        when(issueRepository.findByMeetingIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(closedIssue, openIssue));
        when(decisionRecordRepository.findAllByIssueIdIn(List.of(closedIssue.getId())))
                .thenReturn(List.of(record));
        User owner = mockUser(1L);
        setField(owner, "id", 1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(userRepository.findAllById(List.of(1L))).thenReturn(List.of(owner));

        MeetingRecordDraftResponse response = meetingRecordService.getDraft(1L, 1L);

        assertThat(response.getContent()).contains("M");
        assertThat(response.getContent()).contains("user1");
        assertThat(response.getContent()).contains("Issue");
    }

    // 회의록 조회: 회의가 없으면 MEETING_NOT_FOUND
    @Test
    void getMeetingRecords_MeetingNotFound_ThrowsException() {
        when(meetingRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> meetingRecordService.getMeetingRecords(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_FOUND);
    }

    // 회의록 조회: 팀 멤버가 아니면 TEAM_NOT_MEMBER_BY_MEETINGID
    @Test
    void getMeetingRecords_NotTeamMember_ThrowsException() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("M").build();
        when(meetingRepository.existsById(1L)).thenReturn(true);
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> meetingRecordService.getMeetingRecords(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER_BY_MEETINGID);
    }

    // 회의록 조회: 회의록이 없으면 MEETINGRECORD_NOT_FOUND
    @Test
    void getMeetingRecords_RecordNotFound_ThrowsException() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("M").build();
        when(meetingRepository.existsById(1L)).thenReturn(true);
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);
        when(meetingRecordRepository.findByMeetingId(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> meetingRecordService.getMeetingRecords(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETINGRECORD_NOT_FOUND);
    }

    // 회의록 조회: 저장된 기록 반환
    @Test
    void getMeetingRecords_Success() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("M").build();
        MeetingRecords records = new MeetingRecords(1L, "content");
        when(meetingRepository.existsById(1L)).thenReturn(true);
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);
        when(meetingRecordRepository.findByMeetingId(1L)).thenReturn(Optional.of(records));

        MeetingRecords response = meetingRecordService.getMeetingRecords(1L, 1L);

        assertThat(response.getMeetingId()).isEqualTo(1L);
        assertThat(response.getContent()).isEqualTo("content");
    }

    // 회의록 저장: 회의가 없으면 MEETING_NOT_FOUND
    @Test
    void saveMeetingRecords_MeetingNotFound_ThrowsException() {
        MeetingRecordRequest request = mock(MeetingRecordRequest.class);
        when(meetingRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> meetingRecordService.saveMeetingRecords(1L, request, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_FOUND);
    }

    // 회의록 저장: 회의 소유자가 아니면 MEETING_NOT_OWNER
    @Test
    void saveMeetingRecords_NotOwner_ThrowsException() {
        MeetingRecordRequest request = mock(MeetingRecordRequest.class);
        Meeting meeting = Meeting.builder().teamId(1L).owner(2L).name("M").build();
        when(meetingRepository.existsById(1L)).thenReturn(true);
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));

        assertThatThrownBy(() -> meetingRecordService.saveMeetingRecords(1L, request, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_OWNER);
    }

    // 회의록 저장: 중복 저장이면 MEETINGRECORD_DUPLICATED
    @Test
    void saveMeetingRecords_Duplicated_ThrowsException() {
        MeetingRecordRequest request = mock(MeetingRecordRequest.class);
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("M").build();
        when(meetingRepository.existsById(1L)).thenReturn(true);
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));
        when(meetingRecordRepository.save(org.mockito.ArgumentMatchers.any()))
                .thenThrow(new DataIntegrityViolationException("dup"));

        assertThatThrownBy(() -> meetingRecordService.saveMeetingRecords(1L, request, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETINGRECORD_DUPLICATED);
    }

    // 회의록 저장: 기록 저장 처리
    @Test
    void saveMeetingRecords_Success() {
        MeetingRecordRequest request = mock(MeetingRecordRequest.class);
        when(request.getContent()).thenReturn("content");
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("M").build();
        when(meetingRepository.existsById(1L)).thenReturn(true);
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));

        MeetingRecords records = meetingRecordService.saveMeetingRecords(1L, request, 1L);

        assertThat(records.getMeetingId()).isEqualTo(1L);
        assertThat(records.getContent()).isEqualTo("content");
        verify(meetingRecordRepository).save(org.mockito.ArgumentMatchers.any());
    }

    private User mockUser(Long id) {
        return User.builder()
                .email("user" + id + "@example.com")
                .passwordHash("hash")
                .displayName("user" + id)
                .build();
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new IllegalStateException("Failed to set field: " + fieldName, e);
        }
    }

    @SuppressWarnings("unused")
    private DecisionRecord mockDecisionRecord(Long issueId) {
        DecisionRecord record = new DecisionRecord();
        record.setIssueId(issueId);
        record.setAcceptedBranches(new String[]{"branch"});
        record.setTodos(new String[]{"todo"});
        record.setPrReason(new String[]{"reason"});
        return record;
    }
}
