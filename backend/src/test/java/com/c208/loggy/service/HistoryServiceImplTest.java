package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.entity.meeting.Meeting;
import com.c208.loggy.repository.BranchRepository;
import com.c208.loggy.repository.ChatRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingRepository;
import com.c208.loggy.repository.TeamMemberRepository;
import com.c208.loggy.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoryServiceImplTest {

    @InjectMocks
    private HistoryServiceImpl historyService;

    @Mock
    private MeetingRepository meetingRepository;
    @Mock
    private IssueRepository issueRepository;
    @Mock
    private BranchRepository branchRepository;
    @Mock
    private TeamMemberRepository teamMemberRepository;
    @Mock
    private ChatRepository chatRepository;
    @Mock
    private IssueService issueService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BranchService branchService;

    // GitGraph 조회: 회의가 없으면 MEETING_NOT_FOUND
    @Test
    void getGitGraph_MeetingNotFound_ThrowsException() {
        when(meetingRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> historyService.getGitGraph(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_FOUND);
    }

    // GitGraph 조회: 팀 멤버가 아니면 TEAM_NOT_MEMBER_BY_MEETINGID
    @Test
    void getGitGraph_NotTeamMember_ThrowsException() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("M").build();
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> historyService.getGitGraph(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.TEAM_NOT_MEMBER_BY_MEETINGID);
    }

    // 이슈 히스토리 조회: 이슈가 없으면 ISSUE_NOT_FOUND
    @Test
    void getIssueHistory_IssueNotFound_ThrowsException() {
        when(issueRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> historyService.getIssueHistory(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_FOUND);
    }

    // 브랜치 히스토리 조회: 브랜치가 없으면 BRANCH_NOT_FOUND
    @Test
    void getBranchHistory_BranchNotFound_ThrowsException() {
        when(branchRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> historyService.getBranchHistory(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BRANCH_NOT_FOUND);
    }
}
