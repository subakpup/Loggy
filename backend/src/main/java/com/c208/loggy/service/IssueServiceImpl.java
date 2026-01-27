package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.response.DecisionRecordResponseDto;
import com.c208.loggy.entity.DecisionRecord;
import com.c208.loggy.repository.DecisionRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@RequiredArgsConstructor
@Service
public class IssueServiceImpl implements IssueService{

    private final DecisionRecordRepository decisionRecordRepository;

    @Override
    public DecisionRecordResponseDto getDecisionRecord(Long issueId) {

        //TODO:issueId가 유효한지 검사 (존재하지 않는 이슈 대비)


        //issueId로 decisionRecord 찾기
        DecisionRecord decisionRecord = decisionRecordRepository.findByIssueId(issueId)
                .orElseThrow(()-> new CustomException(ErrorCode.ISSUE_RECORD_NOT_FOUND));

        //TODO:구현된 issue,reviews,acceptedbranches,branches,proposals에서 가져오는 로직 짜기

        return DecisionRecordResponseDto.builder()
                .id(decisionRecord.getId())
                .issueName("금요일 배포 진행 여부")
                .routes(List.of("8팀","백엔드"))
                .decider("함지수")
                .decisionOpinion(List.of("금요일18:00배포진행","배포시 db포함"))
                .decisionReason("이유가 충분하고 합리적입니다.")
                .prReason(List.of("QA통과","마이그레이션 분리로 리스크 감소"))
                .todos(List.of("월요일 아침에 서버 상태 확인","부하테스트 한번 더 하기"))
                .aiCommitSummary(decisionRecord.getAiCommitSummary())
                .createdAt(decisionRecord.getCreatedAt())
                .build();
    }
}
