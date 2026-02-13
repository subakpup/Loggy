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
import com.c208.loggy.repository.*;
import com.c208.loggy.type.IssueStatus;
import com.c208.loggy.type.MeetingStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.toMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class MeetingRecordServiceImpl implements MeetingRecordService {

    private final MeetingRecordRepository meetingRecordRepository;
    private final MeetingRepository meetingRepository;
    private final MeetingMemberRepository meetingMemberRepository;
    private final IssueRepository issueRepository;
    private final UserRepository userRepository;
    private final DecisionRecordRepository decisionRecordRepository;
    private final TeamMemberRepository teamMemberRepository;

    //날짜와 시간 포맷 지정
    private static final DateTimeFormatter MEETING_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public MeetingRecordDraftResponse getDraft(Long meetingId,Long userId) {
        //meetingId가 유효한지 확인
        if(!meetingRepository.existsById(meetingId))
            throw new CustomException(ErrorCode.MEETING_NOT_FOUND);

        //Meeting 가져오기
        Meeting meeting = meetingRepository.findById(meetingId).orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_FOUND));
        //Meeting 끝났는지 확인
        if(meeting.getStatus() != MeetingStatus.FINISHED){
            throw new CustomException(ErrorCode.MEETING_NOT_FINISHED);
        }
        //해당 user가 회의생성자(기록자)인지 확인하기
        if(!meeting.getOwner().equals(userId))
            throw new CustomException(ErrorCode.MEETING_NOT_OWNER);

        //Meeting에 속한 issue들 가져오기
        List<Issue> issueList = issueRepository.findByMeetingIdOrderByCreatedAtDesc(meetingId);
        //CLOSED issueId만 뽑기
        List<Issue> closedIssues = issueList.stream()
                .filter(i -> i.getStatus() == IssueStatus.CLOSED)
                .toList();
        List<Long> closedIssueIds = closedIssues.stream()
                .map(Issue::getId)
                .toList();
        //DecisionRecordMap 만들기
        Map<Long, DecisionRecord> recordMap = decisionRecordRepository
                .findAllByIssueIdIn(closedIssueIds)
                .stream()
                .collect(Collectors.toMap(DecisionRecord::getIssueId, r -> r));

        //content 조립
        //회의 참여자
        String meetingMembers = renderMeetingMembers(meetingMemberRepository.findByMeetingId(meetingId));
        //회의장
        String ownerName = userRepository.findById(meeting.getOwner()).orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND)).getDisplayName();
        //최종결정 요약
        String decisionList = renderDecisions(closedIssues,recordMap);
        //투두리스트(안건별)
        String todoList = renderTodoLists(closedIssues,recordMap);
        //결정문(안건별)
        String decisionRecords = renderDecisionRecords(closedIssues,recordMap);
        //보류/미해결
        String unSolved = renderUnSolved(issueList);


        String markdown = """
                # 📝 회의록: %s
                
                **기간** :  
                %s ~ %s  
                
                **참여자** :  
                %s  
                
                **회의 기록자** :  
                %s  
                
                ---
                
                ## 1. 최종 결정 요약
                
                %s
                
                ## 2. TODO List
                
                %s
                
                ## 3. 안건별 Decision Record
                
                %s
                
                ## 4. 보류 / 미해결
                
                %s
                """.formatted(
                meeting.getName(),
                meeting.getStartedAt().format(MEETING_TIME_FORMAT),
                meeting.getFinishedAt().format(MEETING_TIME_FORMAT),
                meetingMembers,
                ownerName,
                decisionList,
                todoList,
                decisionRecords,
                unSolved
        );
        return new MeetingRecordDraftResponse(markdown);
    }

    @Override
    public MeetingRecords getMeetingRecords(Long meetingId,Long userId) {
        //meetingId가 유효한지 확인
        if(!meetingRepository.existsById(meetingId))
            throw new CustomException(ErrorCode.MEETING_NOT_FOUND);
        //Meeting 가져오기
        Meeting meeting = meetingRepository.findById(meetingId).orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_FOUND));
        //user가 meeting이 속한 팀에 속해있는지 확인
        if(!teamMemberRepository.existsByTeamIdAndUserId(meeting.getTeamId(),userId))
            throw new CustomException(ErrorCode.TEAM_NOT_MEMBER_BY_MEETINGID);
        return meetingRecordRepository.findByMeetingId(meetingId).orElseThrow(() -> new CustomException(ErrorCode.MEETINGRECORD_NOT_FOUND));

    }

    @Transactional
    @Override
    public MeetingRecords saveMeetingRecords(Long meetingId, MeetingRecordRequest meetingRecordRequest,Long userId) {

        //meetingId가 유효한지 확인
        if(!meetingRepository.existsById(meetingId))
            throw new CustomException(ErrorCode.MEETING_NOT_FOUND);
        //Meeting 가져오기
        Meeting meeting = meetingRepository.findById(meetingId).orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_FOUND));

        //해당 user가 회의생성자(기록자)인지 확인하기
        if(!meeting.getOwner().equals(userId))
            throw new CustomException(ErrorCode.MEETING_NOT_OWNER);
        //회의록 entity 생성
        MeetingRecords meetingRecords = new MeetingRecords(
                meetingId,
                meetingRecordRequest.getContent()
        );
        //MeetingRecord 저장
        try {
            meetingRecordRepository.save(meetingRecords);
        } catch (DataIntegrityViolationException e) {

            throw new CustomException(ErrorCode.MEETINGRECORD_DUPLICATED);
        }
        return meetingRecords;
    }

    //참여자 문자열 생성
    private String renderMeetingMembers(List<MeetingMember> members) {
        if (members.isEmpty()) return "- 없음 \n\n";

        //멤버들에 해당하는 userId 목록 뽑기
        List<Long> userIds = members.stream()
                .map(MeetingMember::getUserId)
                .toList();

        //유저 한번에 가져오기 findAllById(userIds) 이용 -> N+1문제 해결
        Map<Long,String> userMap =
                userRepository.findAllById(userIds).stream()
                        .collect(toMap(User::getId, User::getDisplayName));
        //원래 멤버 순서대로 이름을 뽑아서 문자열로 합치기
        return members.stream()
                .map(m->userMap.get(m.getUserId()))
                .collect(Collectors.joining(", "));

    }


    private String renderDecisions(List<Issue> closedIssues, Map<Long, DecisionRecord> recordMap) {
        if (closedIssues.isEmpty()) return "- 없음\n\n";

        return closedIssues.stream()
                .map(issue -> {
                    DecisionRecord record = recordMap.get(issue.getId());
                    if (record == null) throw new CustomException(ErrorCode.ISSUE_RECORD_NOT_FOUND);

                    // branches를 보기 좋게
                    String[] branches = record.getAcceptedBranches();
                    if (branches == null || branches.length == 0) return "- 없음";
                    return Arrays.stream(branches)
                            .map(branch -> "- " + branch)
                            .collect(Collectors.joining("\n"));

                })
                .collect(Collectors.joining("\n\n")) + "\n\n";
    }


    private String renderTodoLists(List<Issue> closedIssues, Map<Long, DecisionRecord> recordMap) {
        if (closedIssues.isEmpty()) return "- 없음\n\n";

        return closedIssues.stream()
                .map(issue -> {
                    DecisionRecord record = recordMap.get(issue.getId());
                    if (record == null) throw new CustomException(ErrorCode.ISSUE_RECORD_NOT_FOUND);

                    String[] todosArr = record.getTodos();
                    String todos = (todosArr == null || todosArr.length == 0)
                            ? ""
                            : Arrays.stream(todosArr)
                                .map(todo -> "- [ ] " + todo)
                                .collect(Collectors.joining("\n"));

                    if (todos.isBlank()) todos = "- 없음";

                    return "### [안건] " + issue.getIssueName() + "\n" + todos;
                })
                .collect(Collectors.joining("\n\n")) + "\n\n";
    }

    private String renderDecisionRecords(List<Issue> closedIssues, Map<Long, DecisionRecord> recordMap) {
        if (closedIssues.isEmpty()) return "- 없음\n\n";

        return closedIssues.stream()
                .map(issue -> {
                    DecisionRecord record = recordMap.get(issue.getId());
                    if (record == null) throw new CustomException(ErrorCode.ISSUE_RECORD_NOT_FOUND);

                    String[] acceptedArr = record.getAcceptedBranches();
                    String accepted = (acceptedArr == null || acceptedArr.length == 0)
                            ? ""
                            : Arrays.stream(acceptedArr)
                                .map(b -> "- " + b)
                                .collect(Collectors.joining("\n"));

                    String[] prReasonArr = record.getPrReason();
                    String prReason = (prReasonArr == null || prReasonArr.length == 0)
                            ? ""
                            : Arrays.stream(prReasonArr)
                                .map(r -> "- " + r)
                                .collect(Collectors.joining("\n"));

                    String[] todosArr = record.getTodos();
                    String todos = (todosArr == null || todosArr.length == 0)
                            ? ""
                            : Arrays.stream(todosArr)
                                .map(t -> "- " + t)
                                .collect(Collectors.joining("\n"));

                    // 회의 내용 요약: 개행으로 분리하여 ul 형식으로 변환
                    String aiSummary = record.getAiCommitSummary();
                    String formattedSummary;
                    if (aiSummary == null || aiSummary.isBlank()) {
                        formattedSummary = "- 없음";
                    } else {
                        formattedSummary = Arrays.stream(aiSummary.split("\n"))
                                .filter(line -> !line.isBlank())
                                .map(line -> {
                                    String trimmed = line.trim();
                                    // 헤딩(#으로 시작)이나 이미 리스트(-)인 경우 그대로 유지
                                    if (trimmed.startsWith("#") || trimmed.startsWith("-")) {
                                        return trimmed;
                                    }
                                    return "- " + trimmed;
                                })
                                .collect(Collectors.joining("\n"));
                        if (formattedSummary.isBlank()) formattedSummary = "- 없음";
                        // 영어 태그를 한글로 치환
                        formattedSummary = formattedSummary
                                .replace("[INFO]", "[정보]")
                                .replace("[OPINION]", "[입장]")
                                .replace("[QUESTION]", "[질문]")
                                .replace("[ANSWER]", "[답변]")
                                .replace("[TODO]", "[할 일]");
                    }

                    String renderedRecord =
                            "- **경로**: " + record.getIssueRoute() + "\n" +
                                    "- **결정자**: " + record.getIssueMaintainer() + "\n\n" +
                                    "**결정 의견**\n" + (accepted.isBlank() ? "- 없음" : accepted) + "\n\n" +
                                    "- **결정 이유**: " + (record.getReviewComment() == null ? "" : record.getReviewComment()) + "\n\n" +
                                    "**제안 근거**\n" + (prReason.isBlank() ? "- 없음" : prReason) + "\n\n" +
                                    "**추후 할 일**\n" + (todos.isBlank() ? "- 없음" : todos) + "\n\n" +
                                    "### 회의 내용 요약\n\n" + formattedSummary;

                    return "### [안건] " + issue.getIssueName() + "\n\n" + renderedRecord;
                })
                .collect(Collectors.joining("\n\n")) + "\n\n";
    }

    //보류/미해결 문자열 생성
    private String renderUnSolved(List<Issue> issueList) {
        if (issueList.isEmpty()) return "- 없음\n\n";

        String result = issueList.stream()
                .filter(issue -> issue.getStatus() != IssueStatus.CLOSED)
                .map(issue -> "- [안건] " + issue.getIssueName())
                .collect(Collectors.joining("\n\n"));

        return result.isEmpty() ? "- 없음\n\n" : result + "\n\n";
    }


}
