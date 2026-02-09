package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.BranchCreateRequest;
import com.c208.loggy.dto.response.BranchDetailResponse;
import com.c208.loggy.dto.response.BranchListResponse;
import com.c208.loggy.dto.response.BranchResponse;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.repository.BranchChatStatsRepository;
import com.c208.loggy.repository.BranchChatStatsRepository.BranchCommitStats;
import com.c208.loggy.repository.BranchRepository;
import com.c208.loggy.repository.ChatRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingMemberRepository;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.BranchStatus;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BranchServiceImplTest {

    @InjectMocks
    private BranchServiceImpl branchService;

    @Mock
    private BranchRepository branchRepository;
    @Mock
    private IssueRepository issueRepository;
    @Mock
    private MeetingMemberRepository meetingMemberRepository;
    @Mock
    private BranchChatStatsRepository branchChatStatsRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ChatRepository chatRepository;
    @Mock
    private ChatRedisService chatRedisService;
    @Mock
    private SimpMessagingTemplate messagingTemplate;
    @Mock
    private NotificationService notificationService;

    // 브랜치 생성: 안건이 없으면 ISSUE_NOT_FOUND
    @Test
    void create_IssueNotFound_ThrowsException() {
        BranchCreateRequest request = mock(BranchCreateRequest.class);
        when(issueRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> branchService.create(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_FOUND);
    }

    // 브랜치 생성: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void create_NotMember_ThrowsException() {
        BranchCreateRequest request = mock(BranchCreateRequest.class);
        Issue issue = mockIssue(1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> branchService.create(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 브랜치 생성: 이름 중복이면 BRANCH_NAME_DUPLICATE
    @Test
    void create_DuplicateName_ThrowsException() {
        BranchCreateRequest request = mock(BranchCreateRequest.class);
        when(request.getName()).thenReturn("feature");
        Issue issue = mockIssue(1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(branchRepository.existsByIssueIdAndName(1L, "feature")).thenReturn(true);

        assertThatThrownBy(() -> branchService.create(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BRANCH_NAME_DUPLICATE);
    }

    // 브랜치 목록 조회: 안건이 없으면 ISSUE_NOT_FOUND
    @Test
    void findByIssueId_IssueNotFound_ThrowsException() {
        when(issueRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> branchService.findByIssueId(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_FOUND);
    }

    // 브랜치 목록 조회: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void findByIssueId_NotMember_ThrowsException() {
        Issue issue = mockIssue(1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> branchService.findByIssueId(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 브랜치 상세 조회: 브랜치가 없으면 BRANCH_NOT_FOUND
    @Test
    void findById_BranchNotFound_ThrowsException() {
        when(branchRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> branchService.findById(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BRANCH_NOT_FOUND);
    }

    // 브랜치 상세 조회: 안건이 없으면 ISSUE_NOT_FOUND
    @Test
    void findById_IssueNotFound_ThrowsException() {
        Branch branch = mockBranch(1L);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(issueRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> branchService.findById(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_FOUND);
    }

    // 브랜치 상세 조회: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void findById_NotMember_ThrowsException() {
        Branch branch = mockBranch(1L);
        Issue issue = mockIssue(1L);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> branchService.findById(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 브랜치 입장: 브랜치가 없으면 BRANCH_NOT_FOUND
    @Test
    void join_BranchNotFound_ThrowsException() {
        when(branchRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> branchService.join(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BRANCH_NOT_FOUND);
    }

    // 브랜치 입장: 안건이 없으면 ISSUE_NOT_FOUND
    @Test
    void join_IssueNotFound_ThrowsException() {
        Branch branch = mockBranch(1L);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(issueRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> branchService.join(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_FOUND);
    }

    // 브랜치 입장: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void join_NotMember_ThrowsException() {
        Branch branch = mockBranch(1L);
        Issue issue = mockIssue(1L);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> branchService.join(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // 브랜치 채택: 브랜치가 없으면 BRANCH_NOT_FOUND
    @Test
    void accept_BranchNotFound_ThrowsException() {
        when(branchRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> branchService.accept(1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BRANCH_NOT_FOUND);
    }

    // 브랜치 채택: 진행 중이 아니면 BRANCH_ALREADY_CLOSED
    @Test
    void accept_AlreadyClosed_ThrowsException() {
        Branch branch = mockBranch(1L);
        branch.accept();
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));

        assertThatThrownBy(() -> branchService.accept(1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BRANCH_ALREADY_CLOSED);
    }

    // 브랜치 기각: 브랜치가 없으면 BRANCH_NOT_FOUND
    @Test
    void reject_BranchNotFound_ThrowsException() {
        when(branchRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> branchService.reject(1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BRANCH_NOT_FOUND);
    }

    // 브랜치 기각: 진행 중이 아니면 BRANCH_ALREADY_CLOSED
    @Test
    void reject_AlreadyClosed_ThrowsException() {
        Branch branch = mockBranch(1L);
        branch.reject();
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));

        assertThatThrownBy(() -> branchService.reject(1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BRANCH_ALREADY_CLOSED);
    }

    // 브랜치 생성: 정상 저장 및 응답 반환
    @Test
    void create_Success_ReturnsResponse() {
        BranchCreateRequest request = mock(BranchCreateRequest.class);
        when(request.getName()).thenReturn("feature");
        when(request.getDescription()).thenReturn("desc");
        Issue issue = mockIssue(1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(branchRepository.existsByIssueIdAndName(1L, "feature")).thenReturn(false);
        when(branchRepository.save(any(Branch.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BranchResponse response = branchService.create(1L, 1L, request);

        assertThat(response.getName()).isEqualTo("feature");
        assertThat(response.getStatus()).isEqualTo(BranchStatus.INPROGRESS.name());
    }

    // 이슈 브랜치 목록 조회: 정상 리스트 반환
    @Test
    void findByIssueId_Success_ReturnsList() {
        Issue issue = mockIssue(1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);

        Branch branch = mockBranch(1L);
        setId(branch, 10L);
        when(branchRepository.findByIssueIdOrderByCreatedAtAsc(1L)).thenReturn(List.of(branch));
        when(branchChatStatsRepository.findCommitStatsByBranchIds(List.of(10L)))
                .thenReturn(List.of(new BranchCommitStats(10L, 3L)));
        when(userRepository.findByIdIn(List.of(1L))).thenReturn(List.of(buildUser(1L, "User1")));

        List<BranchListResponse> result = branchService.findByIssueId(1L, 1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getCommitCount()).isEqualTo(3);
    }

    // 브랜치 상세 조회: 정상 상세 반환
    @Test
    void findById_Success_ReturnsDetail() {
        Branch branch = mockBranch(1L);
        setId(branch, 10L);
        when(branchRepository.findById(10L)).thenReturn(Optional.of(branch));

        Issue issue = mockIssue(1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(branchChatStatsRepository.findCommitStatsByBranchIds(List.of(10L)))
                .thenReturn(List.of(new BranchCommitStats(10L, 2L)));
        when(userRepository.findById(1L)).thenReturn(Optional.of(buildUser(1L, "User1")));

        BranchDetailResponse response = branchService.findById(10L, 1L);

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getCommitCount()).isEqualTo(2);
    }

    // 브랜치 입장: 멤버 검증 통과
    @Test
    void join_Success_AllowsAccess() {
        Branch branch = mockBranch(1L);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        Issue issue = mockIssue(1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);

        assertThatCode(() -> branchService.join(1L, 1L)).doesNotThrowAnyException();
    }

    // 브랜치 채택: 상태 ACCEPTED 반영
    @Test
    void accept_Success_UpdatesStatus() {
        Branch branch = mockBranch(1L);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(issueRepository.findById(1L)).thenReturn(Optional.of(mockIssue(1L)));

        branchService.accept(1L);

        assertThat(branch.getStatus()).isEqualTo(BranchStatus.ACCEPTED);
    }

    // 브랜치 기각: 상태 REJECTED 반영
    @Test
    void reject_Success_UpdatesStatus() {
        Branch branch = mockBranch(1L);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(issueRepository.findById(1L)).thenReturn(Optional.of(mockIssue(1L)));

        branchService.reject(1L);

        assertThat(branch.getStatus()).isEqualTo(BranchStatus.REJECTED);
    }

    private Issue mockIssue(Long meetingId) {
        return Issue.builder()
                .meetingId(meetingId)
                .createdBy(1L)
                .maintainer(1L)
                .issueName("Issue")
                .issueDetail("Detail")
                .build();
    }

    private Branch mockBranch(Long issueId) {
        return Branch.builder()
                .issueId(issueId)
                .createdBy(1L)
                .name("feature")
                .description("desc")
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
