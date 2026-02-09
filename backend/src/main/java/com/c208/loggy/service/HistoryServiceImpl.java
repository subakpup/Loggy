package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.response.*;
import com.c208.loggy.entity.*;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.entity.meeting.Meeting;
import com.c208.loggy.repository.*;
import com.c208.loggy.type.ChatScopeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HistoryServiceImpl implements HistoryService {

    private final MeetingRepository meetingRepository;
    private final IssueRepository issueRepository;
    private final BranchRepository branchRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final ChatRepository chatRepository;
    private final IssueService issueService;
    private final UserRepository userRepository;
    private final BranchService branchService;
    private final AcceptedBranchRepository acceptedBranchRepository;
    private final ProposalRepository proposalRepository;
    private final ReviewRepository reviewRepository;

    @Override
    @Transactional(readOnly = true)
    public GitGraphResponse getGitGraph(Long meetingId, Long userId) {
        // meeting 조회
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_FOUND));
        // meeting이 속한 팀의 멤버인지 userId가지고 검사
        if(!teamMemberRepository.existsByTeamIdAndUserId(meeting.getTeamId(),userId))
            throw new CustomException(ErrorCode.TEAM_NOT_MEMBER_BY_MEETINGID);
        // meetingId에 속한 issue 전체 조회
        List<Issue> issues = issueRepository.findByMeetingIdOrderByCreatedAtAsc(meetingId);

        // issue가 하나도 없는 경우: meeting만 내려주고 issues=[]
        GitGraphResponse.MeetingDto meetingDto =
                new GitGraphResponse.MeetingDto(meeting.getId(), meeting.getName());

        if (issues.isEmpty()) {
            return new GitGraphResponse(meetingDto, new ArrayList<>());
        }

        // issueIds로 branch 전체 조회
        List<Long> issueIds = issues.stream().map(Issue::getId).toList();
        List<Branch> branches = branchRepository.findByIssueIdIn(issueIds);

        // issueId -> IssueNodeDto 맵 생성 (children/branches는 빈 리스트로 시작)
        Map<Long, GitGraphResponse.IssueNodeDto> nodeById = new HashMap<>(issues.size());
        for (Issue issue : issues) {
            GitGraphResponse.IssueNodeDto node = new GitGraphResponse.IssueNodeDto(
                    issue.getId(),
                    issue.getIssueName(),
                    issue.getStatus(),
                    issue.getParentIssue(),
                    new ArrayList<>(),
                    new ArrayList<>()
            );
            nodeById.put(issue.getId(), node);
        }

        // branch를 issueId 기준으로 그룹핑해서 각 노드에 부착
        Map<Long, List<GitGraphResponse.BranchDto>> branchesByIssueId =
                branches.stream()
                        .collect(Collectors.groupingBy(
                                Branch::getIssueId,
                                Collectors.mapping(
                                        b -> new GitGraphResponse.BranchDto(
                                                b.getId(),
                                                b.getName(),
                                                b.getStatus(),
                                                b.getCreatedAt()
                                        ),
                                        Collectors.toList()
                                )
                        ));

        for (Map.Entry<Long, List<GitGraphResponse.BranchDto>> e : branchesByIssueId.entrySet()) {
            GitGraphResponse.IssueNodeDto node = nodeById.get(e.getKey());
            if (node != null) {
                // node 내부 리스트에 addAll (DTO가 가진 addBranch 메서드 써도 됨)
                for (GitGraphResponse.BranchDto bd : e.getValue()) {
                    node.addBranch(bd);
                }
            }
        }

        // parentIssue 기준으로 트리 구성
        List<GitGraphResponse.IssueNodeDto> roots = new ArrayList<>();

        for (Issue issue : issues) {
            Long issueId = issue.getId();
            Long parentId = issue.getParentIssue();

            GitGraphResponse.IssueNodeDto current = nodeById.get(issueId);

            if (parentId == null) {
                roots.add(current); // 루트
            } else {
                GitGraphResponse.IssueNodeDto parent = nodeById.get(parentId);
                // 부모가 같은 meeting 내에 존재할 때만 연결 (데이터 꼬임 방지)
                if (parent != null) parent.addChild(current);
                else roots.add(current); // 부모를 못 찾으면 루트로 처리(안전)
            }
        }

        //  정렬 규칙
        // - 루트 이슈 / 자식 이슈: id 오름차순
        // - 브랜치: createdAt 오름차순 또는 id 오름차순
        sortTreeById(roots);

        return new GitGraphResponse(meetingDto, roots);
    }
    //이슈 클릭시 나오는 이슈 상세조회
    @Override
    public IssueHistoryResponse getIssueHistory(Long issueId, Long userId) {

        //issueId가 유효한지 확인
        if(!issueRepository.existsById(issueId))
            throw new CustomException(ErrorCode.ISSUE_NOT_FOUND);

        //issueid로 결정문 가져오기
        DecisionRecordResponseDto decisionRecord = issueService.getDecisionRecord(issueId,userId);

        //chats 에서 계층타입과 계층 id로 커밋채팅들 가져오기
        List<Chat> chats = chatRepository.findByScopeTypeAndScopeIdOrderBySeqAsc(ChatScopeType.ISSUE,issueId);
        List<CommitChatResponse> commitChats = getCommitChatsWithDisplayName(chats);


        return IssueHistoryResponse.builder()
                .decisionRecord(decisionRecord)
                .commitChats(commitChats)
                .build();
    }
    //브랜치 클릭시 나오는 브랜치 상세조회(커밋채팅 내역 + PR/Review)
    @Override
    @Transactional(readOnly = true)
    public BranchHistoryResponse getBranchHistory(Long branchId, Long userId) {
        //branchId 유효한지 확인
        if(!branchRepository.existsById(branchId))
            throw new CustomException(ErrorCode.BRANCH_NOT_FOUND);
        //branch 채팅 가져오기
        List<Chat> chats = branchService.getBranchChats(branchId);
        List<CommitChatResponse> commitChats = getCommitChatsWithDisplayName(chats);

        // PR/Review 정보 조회
        BranchHistoryResponse.ProposalHistoryDto proposalDto = getProposalForBranch(branchId);

        return BranchHistoryResponse.builder()
                .commitChats(commitChats)
                .proposal(proposalDto)
                .build();
    }

    /**
     * 브랜치에 연결된 PR 정보 조회
     */
    private BranchHistoryResponse.ProposalHistoryDto getProposalForBranch(Long branchId) {
        // 브랜치가 포함된 PR 찾기
        List<AcceptedBranch> acceptedBranches = acceptedBranchRepository.findByBranchId(branchId);
        if (acceptedBranches.isEmpty()) {
            return null;
        }

        // 첫 번째 PR 사용 (일반적으로 하나)
        Long prId = acceptedBranches.get(0).getPrId();
        Proposal proposal = proposalRepository.findById(prId).orElse(null);
        if (proposal == null) {
            return null;
        }

        // PR 생성자 이름 조회
        String creatorName = userRepository.findById(proposal.getCreatorId())
                .map(User::getDisplayName)
                .orElse("알 수 없음");

        // Review 조회
        BranchHistoryResponse.ReviewHistoryDto reviewDto = reviewRepository.findTopByPrIdOrderByCreatedAtDesc(prId)
                .map(review -> {
                    String reviewerName = userRepository.findById(review.getReviewerId())
                            .map(User::getDisplayName)
                            .orElse("알 수 없음");
                    return BranchHistoryResponse.ReviewHistoryDto.builder()
                            .id(review.getId())
                            .status(review.getStatus())
                            .comment(review.getComment())
                            .reviewerName(reviewerName)
                            .createdAt(review.getCreatedAt())
                            .build();
                })
                .orElse(null);

        return BranchHistoryResponse.ProposalHistoryDto.builder()
                .id(proposal.getId())
                .title(proposal.getTitle())
                .creatorName(creatorName)
                .prReason(proposal.getPrReason() != null ? Arrays.asList(proposal.getPrReason()) : null)
                .createdAt(proposal.getCreatedAt())
                .review(reviewDto)
                .build();
    }

    //tree 정렬하는 메서드
    private void sortTreeById(List<GitGraphResponse.IssueNodeDto> nodes) {
        if (nodes == null) return;

        nodes.sort(Comparator.comparing(GitGraphResponse.IssueNodeDto::getId));

        for (GitGraphResponse.IssueNodeDto node : nodes) {
            if (node.getBranches() != null) {
                node.getBranches().sort(Comparator.comparing(GitGraphResponse.BranchDto::getId));
            }
            sortTreeById(node.getChildren());
        }

    }

    //채팅 구성하기 (사용자 이름 표시)
    public List<CommitChatResponse> getCommitChatsWithDisplayName(List<Chat> chats){
        //chats 에서 userId 수집
        List<Long> userIds = chats.stream()
                .map(Chat::getUserId)
                .collect(Collectors.toList());
        //user 한번에 조회
        Map<Long, String> userNameById =
                userRepository.findByIdIn(userIds).stream()
                        .collect(Collectors.toMap(
                                User::getId,
                                User::getDisplayName
                        ));
        //map으로 변환
        List<CommitChatResponse> commitChats = chats.stream()
                .map(chat -> CommitChatResponse.builder()
                        .id(chat.getId())
                        .userName(
                                userNameById.getOrDefault(chat.getUserId(), "알 수 없음")
                        )
                        .chatType(chat.getChatType())
                        .content(chat.getContent())
                        .sendAt(chat.getSendAt())
                        .build())
                .toList();
        return commitChats;
    }

}
