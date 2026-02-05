package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.response.BranchHistoryResponse;
import com.c208.loggy.dto.response.DecisionRecordResponseDto;
import com.c208.loggy.dto.response.GitGraphResponse;
import com.c208.loggy.dto.response.IssueHistoryResponse;
import com.c208.loggy.entity.meeting.Meeting;
import com.c208.loggy.entity.Chat;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.repository.BranchRepository;
import com.c208.loggy.repository.ChatRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingRepository;
import com.c208.loggy.repository.AcceptedBranchRepository;
import com.c208.loggy.repository.ProposalRepository;
import com.c208.loggy.repository.ReviewRepository;
import com.c208.loggy.repository.TeamMemberRepository;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.ChatScopeType;
import com.c208.loggy.type.ChatType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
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
    @Mock
    private AcceptedBranchRepository acceptedBranchRepository;
    @Mock
    private ProposalRepository proposalRepository;
    @Mock
    private ReviewRepository reviewRepository;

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

    // GitGraph 조회: 이슈/브랜치 정렬 포함 반환
    @Test
    void getGitGraph_Success_ReturnsSortedGraph() {
        Meeting meeting = Meeting.builder().teamId(1L).owner(1L).name("M").build();
        setField(meeting, "id", 1L);
        Issue issueA = Issue.builder()
                .meetingId(1L)
                .createdBy(1L)
                .maintainer(1L)
                .issueName("A")
                .issueDetail("detail")
                .build();
        Issue issueB = Issue.builder()
                .meetingId(1L)
                .createdBy(1L)
                .maintainer(1L)
                .issueName("B")
                .issueDetail("detail")
                .build();
        setField(issueA, "id", 2L);
        setField(issueB, "id", 1L);
        Branch branch1 = Branch.builder()
                .issueId(2L)
                .createdBy(1L)
                .name("b1")
                .build();
        Branch branch2 = Branch.builder()
                .issueId(2L)
                .createdBy(1L)
                .name("b2")
                .build();
        setField(branch1, "id", 3L);
        setField(branch2, "id", 2L);
        when(meetingRepository.findById(1L)).thenReturn(Optional.of(meeting));
        when(teamMemberRepository.existsByTeamIdAndUserId(1L, 1L)).thenReturn(true);
        when(issueRepository.findByMeetingIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of(issueA, issueB));
        when(branchRepository.findByIssueIdIn(List.of(2L, 1L)))
                .thenReturn(List.of(branch1, branch2));

        GitGraphResponse response = historyService.getGitGraph(1L, 1L);

        assertThat(response.getMeeting().getId()).isEqualTo(1L);
        assertThat(response.getIssues()).hasSize(2);
        assertThat(response.getIssues().get(0).getId()).isEqualTo(1L);
        GitGraphResponse.IssueNodeDto issueNode = response.getIssues().stream()
                .filter(node -> node.getId().equals(2L))
                .findFirst()
                .orElseThrow();
        assertThat(issueNode.getBranches()).hasSize(2);
        assertThat(issueNode.getBranches().get(0).getId()).isEqualTo(2L);
        assertThat(issueNode.getBranches().get(1).getId()).isEqualTo(3L);
    }

    // 이슈 히스토리 조회: 이슈가 없으면 ISSUE_NOT_FOUND
    @Test
    void getIssueHistory_IssueNotFound_ThrowsException() {
        when(issueRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> historyService.getIssueHistory(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_FOUND);
    }

    // 이슈 히스토리 조회: 결정문 + 커밋 채팅 반환
    @Test
    void getIssueHistory_Success_ReturnsDecisionAndChats() {
        when(issueRepository.existsById(1L)).thenReturn(true);
        DecisionRecordResponseDto decision = DecisionRecordResponseDto.builder()
                .id(1L)
                .issueName("Issue")
                .routes("main")
                .decider("owner")
                .build();
        when(issueService.getDecisionRecord(1L, 1L)).thenReturn(decision);
        Chat chat = Chat.builder()
                .id(1L)
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(1L)
                .chatType(ChatType.INFO)
                .content("msg")
                .seq(1L)
                .sendAt(LocalDateTime.now())
                .build();
        when(chatRepository.findByScopeTypeAndScopeIdOrderBySeqAsc(ChatScopeType.ISSUE, 1L))
                .thenReturn(List.of(chat));
        User user = mockUser(1L);
        setField(user, "id", 1L);
        when(userRepository.findByIdIn(List.of(1L))).thenReturn(List.of(user));

        IssueHistoryResponse response = historyService.getIssueHistory(1L, 1L);

        assertThat(response.getDecisionRecord()).isEqualTo(decision);
        assertThat(response.getCommitChats()).hasSize(1);
        assertThat(response.getCommitChats().get(0).getUserName()).isEqualTo("user1");
    }

    // 브랜치 히스토리 조회: 브랜치가 없으면 BRANCH_NOT_FOUND
    @Test
    void getBranchHistory_BranchNotFound_ThrowsException() {
        when(branchRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> historyService.getBranchHistory(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BRANCH_NOT_FOUND);
    }

    // 브랜치 히스토리 조회: 커밋 채팅 반환
    @Test
    void getBranchHistory_Success_ReturnsCommitChats() {
        when(branchRepository.existsById(1L)).thenReturn(true);
        Chat chat = Chat.builder()
                .id(1L)
                .scopeType(ChatScopeType.BRANCH)
                .scopeId(1L)
                .userId(1L)
                .chatType(ChatType.INFO)
                .content("msg")
                .seq(1L)
                .sendAt(LocalDateTime.now())
                .build();
        when(branchService.getBranchChats(1L)).thenReturn(List.of(chat));
        User user = mockUser(1L);
        setField(user, "id", 1L);
        when(userRepository.findByIdIn(List.of(1L))).thenReturn(List.of(user));
        when(acceptedBranchRepository.findByBranchId(1L)).thenReturn(List.of());

        BranchHistoryResponse response = historyService.getBranchHistory(1L, 1L);

        assertThat(response.getCommitChats()).hasSize(1);
        assertThat(response.getCommitChats().get(0).getUserName()).isEqualTo("user1");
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
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new IllegalStateException("Failed to set field: " + fieldName, e);
        }
    }
}
