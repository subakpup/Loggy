package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.ProposalCreateRequest;
import com.c208.loggy.dto.request.ProposalReviewRequest;
import com.c208.loggy.dto.response.ProposalDetailResponse;
import com.c208.loggy.dto.response.ProposalResponse;
import com.c208.loggy.dto.response.ProposalReviewResponse;
import com.c208.loggy.entity.*;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.event.DecisionGenerateRequestedEvent;
import com.c208.loggy.repository.*;
import com.c208.loggy.type.ChatScopeType;
import com.c208.loggy.type.ChatType;
import com.c208.loggy.type.ReviewStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class ProposalServiceImpl implements ProposalService {

    private final ProposalRepository proposalRepository;
    private final AcceptedBranchRepository acceptedBranchRepository;
    private final IssueRepository issueRepository;
    private final BranchRepository branchRepository;
    private final MeetingMemberRepository meetingMemberRepository;
    private final ReviewRepository reviewRepository;
    private final DecisionRecordRepository decisionRecordRepository;
    private final UserRepository userRepository;
    private final DecisionStatusRedisService decisionStatusRedisService;
    private final ApplicationEventPublisher eventPublisher;
    private final SimpMessagingTemplate messagingTemplate;
    private final ChatRepository chatRepository;
    private final ChatRedisService chatRedisService;

    /**
     * PR 생성.
     * 1) 안건 조회 및 회의 멤버 검증
     * 2) 요청된 브랜치들이 해당 안건 소속인지 검증
     * 3) Proposal 저장
     * 4) accepted_branches 브릿지 테이블에 브랜치 매핑 저장
     */
    @Override
    @Transactional
    public ProposalResponse create(Long issueId, Long userId, ProposalCreateRequest request) {
        // 안건 조회 및 회의 멤버 검증
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        // 요청된 브랜치들이 해당 안건 소속인지 검증
        List<Branch> branches = branchRepository.findByIssueIdOrderByCreatedAtAsc(issueId);
        List<Long> validBranchIds = branches.stream().map(Branch::getId).toList();
        for (Long branchId : request.getBranches()) {
            if (!validBranchIds.contains(branchId)) {
                throw new CustomException(ErrorCode.PROPOSAL_INVALID_BRANCH);
            }
        }

        // PR 본문: prReason을 줄바꿈으로 합쳐서 저장
        String prContent = request.getPrReason() != null
                ? String.join("\n", request.getPrReason())
                : "";

        // 선택된 브랜치들의 TODO 커밋 내용을 수집하여 Proposal.todos에 저장
        List<String> todos = chatRepository.findByScopeTypeAndScopeIdInAndChatType(
                        ChatScopeType.BRANCH, request.getBranches(), ChatType.TODO)
                .stream()
                .map(Chat::getContent)
                .toList();

        // Proposal 엔티티 생성 및 저장
        Proposal proposal = Proposal.builder()
                .issueId(issueId)
                .creatorId(userId)
                .title(issue.getIssueName())
                .prContent(prContent)
                .prReason(request.getPrReason())
                .todos(todos)
                .build();
        proposalRepository.save(proposal);

        // accepted_branches 브릿지 테이블에 브랜치 매핑 저장
        List<AcceptedBranch> acceptedBranches = request.getBranches().stream()
                .map(branchId -> new AcceptedBranch(proposal.getId(), branchId))
                .toList();
        acceptedBranchRepository.saveAll(acceptedBranches);

        // PR 생성 시 안건 상태를 IN_REVIEW로 변경
        issue.toInReview();

        // WebSocket으로 Issue 상태 변경 이벤트 발행
        messagingTemplate.convertAndSend(
                "/sub/issues/" + issueId + "/status",
                Map.of(
                        "eventType", "STATUS_CHANGED",
                        "data", Map.of(
                                "issueId", issueId,
                                "status", "IN_REVIEW"
                        )
                )
        );

        return ProposalResponse.from(proposal);
    }

    /**
     * PR 상세 조회.
     * Proposal 정보와 포함된 브랜치 ID 목록을 반환한다.
     */
    @Override
    public ProposalDetailResponse findById(Long proposalId, Long userId) {
        // PR 조회
        Proposal proposal = proposalRepository.findById(proposalId)
                .orElseThrow(() -> new CustomException(ErrorCode.PROPOSAL_NOT_FOUND));

        // 회의 멤버 검증
        Issue issue = issueRepository.findById(proposal.getIssueId())
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        // 포함된 브랜치 ID 목록 조회
        List<Long> branchIds = acceptedBranchRepository.findByPrId(proposalId).stream()
                .map(AcceptedBranch::getBranchId)
                .toList();

        // prReason 배열 → List 변환
        List<String> prReason = proposal.getPrReason() != null
                ? Arrays.asList(proposal.getPrReason())
                : List.of();

        return ProposalDetailResponse.builder()
                .id(proposal.getId())
                .branches(branchIds)
                .prReason(prReason)
                .build();
    }

    /**
     * 제안 리뷰 후 결정문 생성
     */
    @Override
    @Transactional
    public ProposalReviewResponse reviewProposal(ProposalReviewRequest request, Long proposalId, Long userId) {
        //Proposal 조회
        Proposal proposal = proposalRepository.findById(proposalId).orElseThrow(()->new CustomException(ErrorCode.PROPOSAL_NOT_FOUND));
        //Proposal에 연결된 branch들 조회
        List<AcceptedBranch> branches = acceptedBranchRepository.findByPrId(proposalId);
        //리뷰 저장
        Review review = Review.builder()
                .prId(proposalId)
                .reviewerId(userId)
                .status(request.getStatus())
                .comment(request.getComment())
                .build();
        reviewRepository.save(review);
        //이슈 찾기
        Issue issue = issueRepository.findById(proposal.getIssueId())
                .orElseThrow(()->new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        //채택시 (이슈 close, decisionRecord 생성)
        if(request.getStatus() == ReviewStatus.ACCEPTED){

            //이슈 루트 만들기
            String issueRoute = issueRepository.findIssueRoute(issue.getId());
            //String[] acceptedBranches 만들기
            String[] acceptedBranches = branches.stream()
                    .map(ab -> branchRepository.findById(ab.getBranchId())
                            .orElseThrow()
                            .getName())
                    .toArray(String[]::new);

            //decision record 생성
            DecisionRecord decisionRecord = DecisionRecord.builder()
                    .issueId(issue.getId())
                    .prId(proposal.getId())
                    .issueTitle(issue.getIssueName())
                    .issueRoute(issueRoute)
                    .issueMaintainer(userRepository.findById(userId).orElseThrow(()-> new CustomException(ErrorCode.USER_NOT_FOUND)).getDisplayName())
                    .acceptedBranches(acceptedBranches)
                    .reviewComment(request.getComment())
                    .prReason(proposal.getPrReason())
                    .todos(proposal.getTodos())
                    .aiCommitSummary(null)
                    .build();

            //이슈 닫기
            closeIssue(issue.getId());
            // WebSocket으로 Issue 상태 변경 이벤트 발행
            messagingTemplate.convertAndSend(
                    "/sub/issues/" + issue.getId() + "/status",
                    Map.of(
                            "eventType", "STATUS_CHANGED",
                            "data", Map.of(
                                    "issueId", issue.getId(),
                                    "status", "CLOSED"
                            )
                    )
            );
            chatRedisService.deleteAllMessages(ChatScopeType.ISSUE, issue.getId());
            // 이슈에 속한 브랜치 채팅도 모두 휘발 처리
            List<Branch> issueBranches = branchRepository.findByIssueIdOrderByCreatedAtAsc(issue.getId());
            for (Branch branch : issueBranches) {
                chatRedisService.deleteAllMessages(ChatScopeType.BRANCH, branch.getId());
            }
            decisionRecordRepository.save(decisionRecord);
            //redis 상태 pending 저장
            decisionStatusRedisService.setPending(decisionRecord.getId());
            //커밋 이후 비동기 생성 트리거
            eventPublisher.publishEvent(new DecisionGenerateRequestedEvent(decisionRecord.getId()));
            //응답하기
            return ProposalReviewResponse.builder()
                    .reviewId(review.getId())
                    .statusUrl("api/v1/issues/"+issue.getId()+"/decision-record/status")
                    .build();
        }
        //기각시 (accepted branches 삭제)
        //issue 다시 오픈
        openIssue(issue.getId());
        // WebSocket으로 Issue 상태 변경 이벤트 발행
        messagingTemplate.convertAndSend(
                "/sub/issues/" + issue.getId() + "/status",
                Map.of(
                        "eventType", "STATUS_CHANGED",
                        "data", Map.of(
                                "issueId", issue.getId(),
                                "status", "OPEN"
                        )
                )
        );
        int result = acceptedBranchRepository.deleteByPrId(proposal.getId());
        return ProposalReviewResponse.builder()
                .reviewId(review.getId())
                .statusUrl(null)
                .build(); // 기각 시 decision 생성 x
    }

    /**
     * 회의 멤버 여부를 검증한다.
     */
    private void validateMeetingMember(Long meetingId, Long userId) {
        if (!meetingMemberRepository.existsByMeetingIdAndUserId(meetingId, userId)) {
            throw new CustomException(ErrorCode.MEETING_NOT_MEMBER);
        }
    }

    /**
     * 이슈 닫는 메서드
     */
    @Transactional
    public void closeIssue(Long issueId){
        int updated = issueRepository.closeIssue(issueId);
        if(updated== 0){
            //이미 close거나 없는경우
        }
    }
    /**
     * 이슈 다시 오픈하는 메서드
     */
    @Transactional
    public void openIssue(Long issueId){
        int updated = issueRepository.openIssue(issueId);
        if(updated== 0){
            //이미 close거나 없는경우
        }
    }

    /**
     * Issue에 속한 PR 목록 조회
     */
    @Override
    public List<ProposalResponse> getProposalsByIssueId(Long issueId, Long userId) {
        Issue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
        validateMeetingMember(issue.getMeetingId(), userId);

        List<Proposal> proposals = proposalRepository.findByIssueIdOrderByCreatedAtDesc(issueId);
        return proposals.stream()
                .map(ProposalResponse::from)
                .toList();
    }

}
