package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.MeetingRecordRequest;
import com.c208.loggy.dto.response.MeetingRecordDraftResponse;
import com.c208.loggy.entity.DecisionRecord;
import com.c208.loggy.entity.MeetingRecords;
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
import java.util.stream.Collectors;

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

    //날짜와 시간 포맷 지정
    private static final DateTimeFormatter MEETING_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public MeetingRecordDraftResponse getDraft(Long meetingId) {


        //meetingId가 유효한지 확인
        if(!meetingRepository.existsById(meetingId))
            throw new CustomException(ErrorCode.MEETING_NOT_FOUND);
        //Meeting 가져오기
        Meeting meeting = meetingRepository.findById(meetingId).orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_FOUND));
        //Meeting 끝났는지 확인
        if(meeting.getStatus() != MeetingStatus.FINISHED){
            throw new CustomException(ErrorCode.MEETING_NOT_FINISHED);
        }
        //Meeting에 속한 issue들 가져오기
        List<Issue> issueList = issueRepository.findByMeetingIdOrderByCreatedAtDesc(meetingId);

        //content 조립
        //회의 참여자
        String meetingMembers = renderMeetingMembers(meetingMemberRepository.findByMeetingId(meetingId));
        //회의장
        String ownerName = userRepository.findById(meeting.getOwner()).orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND)).getDisplayName();
        //최종결정 요약
        String decisionList = renderDecisions(issueList);
        //투두리스트(안건별)
        String todoList = renderTodoLists(issueList);
        //결정문(안건별)
        String decisionRecords = renderDecisionRecords(issueList);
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
        log.info("markdown raw:\n{}", markdown);
        log.info("contains literal \\n? {}", markdown.contains("\\n"));
        return new MeetingRecordDraftResponse(markdown);

    }

    @Override
    public MeetingRecords getMeetingRecords(Long meetingId) {
        //meetingId가 유효한지 확인
        if(!meetingRepository.existsById(meetingId))
            throw new CustomException(ErrorCode.MEETING_NOT_FOUND);
        return meetingRecordRepository.findByMeetingId(meetingId).orElseThrow(() -> new CustomException(ErrorCode.MEETINGRECORD_NOT_FOUND));

    }

    @Transactional
    @Override
    public MeetingRecords saveMeetingRecords(Long meetingId, MeetingRecordRequest meetingRecordRequest) {

        //meetingId가 유효한지 확인
        if(!meetingRepository.existsById(meetingId))
            throw new CustomException(ErrorCode.MEETING_NOT_FOUND);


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

        return members.stream()
                .map(m -> userRepository.findById(m.getUserId()).orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND)).getDisplayName())
                .collect(Collectors.joining(", "));
    }

    //최종결정 요약 문자열 생성
    private String renderDecisions(List<Issue> issueList) {
        if (issueList.isEmpty()) return "- 없음 \n\n";

        return issueList.stream()
                .filter(issue -> issue.getStatus() == IssueStatus.CLOSED)
                .map(issue -> {
                    DecisionRecord record = decisionRecordRepository.findByIssueId(issue.getId())
                            .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_RECORD_NOT_FOUND));
                    return Arrays.stream(record.getAcceptedBranches())
                            .map(branch -> " - " + branch)
                            .collect(Collectors.joining("\n\n"));
                })
                .collect(Collectors.joining("\n\n"));

    }

    //투두리스트(안건별) 문자열 생성
    private String renderTodoLists(List<Issue> issueList) {
        if (issueList.isEmpty()) return "- 없음 \n\n";

        return issueList.stream()
                .filter(issue -> issue.getStatus() == IssueStatus.CLOSED)
                .map(issue -> {
                    DecisionRecord record = decisionRecordRepository.findByIssueId(issue.getId())
                            .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_RECORD_NOT_FOUND));
                    String todos = Arrays.stream(record.getTodos())
                            .map(todo -> "[ ] " + todo)
                            .collect(Collectors.joining("\n\n"));
                    return "### [안건] " + issue.getIssueName() + "\n\n" + todos;
                })
                .collect(Collectors.joining("\n\n"));

    }

    //결정문(안건별) 문자열 생성
    private String renderDecisionRecords(List<Issue> issueList) {
        if (issueList.isEmpty()) return "- 없음 \n\n";

        return issueList.stream()
                .filter(issue -> issue.getStatus() == IssueStatus.CLOSED)
                .map(issue -> {
                    DecisionRecord record = decisionRecordRepository.findByIssueId(issue.getId())
                            .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_RECORD_NOT_FOUND));
                    //채택의견
                    String renderedAcceptedBranches = Arrays.stream(record.getAcceptedBranches())
                            .map(branch -> "  - " + branch)
                            .collect(Collectors.joining("\n\n"));
                    //제안 근거
                    String renderedPrReason = Arrays.stream(record.getPrReason())
                            .map(reason -> "  - " + reason)
                            .collect(Collectors.joining("\n\n"));
                    ;
                    //추후 할일
                    String renderedTodos = Arrays.stream(record.getTodos())
                            .map(todo -> "  - " + todo)
                            .collect(Collectors.joining("\n\n"));
                    ;

                    String renderedRecord = "- 경로: " + record.getIssueRoute() + "\n\n" +
                            "- 결정자: " + record.getIssueMaintainer() + "\n\n" +
                            "- 결정 의견: " + "\n\n" + renderedAcceptedBranches + "\n\n" +
                            "- 결정 이유: " + "\n\n" + record.getReviewComment() + "\n\n" +
                            "- 제안 근거: " + "\n\n" + renderedPrReason + "\n\n" +
                            "- 추후 할 일: " + "\n\n" + renderedTodos + "\n\n" +
                            "- 회의 내용 요약: " + "\n\n" + record.getAiCommitSummary();
                    return "### 안건: " + issue.getIssueName() + "\n\n" + renderedRecord;
                })
                .collect(Collectors.joining("\n\n"));
    }

    //보류/미해결 문자열 생성
    private String renderUnSolved(List<Issue> issueList) {
        if (issueList.isEmpty()) return "- 없음 \n\n";

        return issueList.stream()
                .filter(issue -> issue.getStatus() != IssueStatus.CLOSED)
                .map(issue -> "- [안건] " + issue.getIssueName())
                .collect(Collectors.joining("\n\n"));
    }


}
