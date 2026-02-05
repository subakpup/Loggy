package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.ProposalCreateRequest;
import com.c208.loggy.dto.response.ProposalDetailResponse;
import com.c208.loggy.dto.response.ProposalResponse;
import com.c208.loggy.entity.AcceptedBranch;
import com.c208.loggy.entity.Proposal;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.repository.AcceptedBranchRepository;
import com.c208.loggy.repository.BranchRepository;
import com.c208.loggy.repository.ChatRepository;
import com.c208.loggy.repository.DecisionRecordRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingMemberRepository;
import com.c208.loggy.repository.ProposalRepository;
import com.c208.loggy.repository.ReviewRepository;
import com.c208.loggy.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProposalServiceImplTest {

    @InjectMocks
    private ProposalServiceImpl proposalService;

    @Mock
    private ProposalRepository proposalRepository;
    @Mock
    private AcceptedBranchRepository acceptedBranchRepository;
    @Mock
    private IssueRepository issueRepository;
    @Mock
    private BranchRepository branchRepository;
    @Mock
    private MeetingMemberRepository meetingMemberRepository;
    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private DecisionRecordRepository decisionRecordRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DecisionStatusRedisService decisionStatusRedisService;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private SimpMessagingTemplate messagingTemplate;
    @Mock
    private ChatRepository chatRepository;
    @Mock
    private ChatRedisService chatRedisService;

    // PR 생성: 안건이 없으면 ISSUE_NOT_FOUND
    @Test
    void create_IssueNotFound_ThrowsException() {
        ProposalCreateRequest request = mock(ProposalCreateRequest.class);
        when(issueRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> proposalService.create(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_FOUND);
    }

    // PR 생성: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void create_NotMember_ThrowsException() {
        ProposalCreateRequest request = mock(ProposalCreateRequest.class);
        Issue issue = mockIssue(1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> proposalService.create(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // PR 생성: 브랜치가 안건 소속이 아니면 PROPOSAL_INVALID_BRANCH
    @Test
    void create_InvalidBranch_ThrowsException() {
        ProposalCreateRequest request = mock(ProposalCreateRequest.class);
        when(request.getBranches()).thenReturn(List.of(99L));
        Issue issue = mockIssue(1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(branchRepository.findByIssueIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of(Branch.builder().issueId(1L).createdBy(1L).name("b1").build()));

        assertThatThrownBy(() -> proposalService.create(1L, 1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.PROPOSAL_INVALID_BRANCH);
    }

    // PR 생성: 제안 저장 및 브랜치 매핑
    @Test
    void create_Success() {
        ProposalCreateRequest request = mock(ProposalCreateRequest.class);
        when(request.getBranches()).thenReturn(List.of(10L, 11L));
        when(request.getPrReason()).thenReturn(List.of("reason1", "reason2"));
        Issue issue = mockIssue(1L);
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        Branch branch1 = Branch.builder().issueId(1L).createdBy(1L).name("b1").build();
        Branch branch2 = Branch.builder().issueId(1L).createdBy(1L).name("b2").build();
        setField(branch1, "id", 10L);
        setField(branch2, "id", 11L);
        when(branchRepository.findByIssueIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of(branch1, branch2));
        when(chatRepository.findByScopeTypeAndScopeIdInAndChatType(any(), any(), any()))
                .thenReturn(List.of());
        when(proposalRepository.save(any(Proposal.class))).thenAnswer(invocation -> {
            Proposal proposal = invocation.getArgument(0);
            setField(proposal, "id", 100L);
            return proposal;
        });

        ProposalResponse response = proposalService.create(1L, 1L, request);

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getStatus()).isEqualTo("open");
        assertThat(response.getCreatedAt()).isNotNull();
        verify(acceptedBranchRepository).saveAll(any());
    }

    // PR 조회: PR이 없으면 PROPOSAL_NOT_FOUND
    @Test
    void findById_ProposalNotFound_ThrowsException() {
        when(proposalRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> proposalService.findById(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.PROPOSAL_NOT_FOUND);
    }

    // PR 조회: 안건이 없으면 ISSUE_NOT_FOUND
    @Test
    void findById_IssueNotFound_ThrowsException() {
        Proposal proposal = Proposal.builder()
                .issueId(1L)
                .creatorId(1L)
                .title("title")
                .prContent("")
                .build();
        when(proposalRepository.findById(1L)).thenReturn(Optional.of(proposal));
        when(issueRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> proposalService.findById(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ISSUE_NOT_FOUND);
    }

    // PR 조회: 회의 멤버가 아니면 MEETING_NOT_MEMBER
    @Test
    void findById_NotMember_ThrowsException() {
        Proposal proposal = Proposal.builder()
                .issueId(1L)
                .creatorId(1L)
                .title("title")
                .prContent("")
                .build();
        Issue issue = mockIssue(1L);
        when(proposalRepository.findById(1L)).thenReturn(Optional.of(proposal));
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> proposalService.findById(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.MEETING_NOT_MEMBER);
    }

    // PR 상세 조회: 브랜치/사유 포함 반환
    @Test
    void findById_Success() {
        Proposal proposal = Proposal.builder()
                .issueId(1L)
                .creatorId(1L)
                .title("title")
                .prContent("content")
                .prReason(List.of("reason1"))
                .build();
        setField(proposal, "id", 10L);
        Issue issue = mockIssue(1L);
        when(proposalRepository.findById(10L)).thenReturn(Optional.of(proposal));
        when(issueRepository.findById(1L)).thenReturn(Optional.of(issue));
        when(meetingMemberRepository.existsByMeetingIdAndUserId(1L, 1L)).thenReturn(true);
        when(acceptedBranchRepository.findByPrId(10L))
                .thenReturn(List.of(new AcceptedBranch(10L, 100L)));

        ProposalDetailResponse response = proposalService.findById(10L, 1L);

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getBranches()).containsExactly(100L);
        assertThat(response.getPrReason()).containsExactly("reason1");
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
