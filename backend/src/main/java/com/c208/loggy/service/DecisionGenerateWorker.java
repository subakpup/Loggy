package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.AiDecisionRequest;
import com.c208.loggy.entity.AcceptedBranch;
import com.c208.loggy.entity.Chat;
import com.c208.loggy.entity.DecisionRecord;
import com.c208.loggy.external.FastApiClient;
import com.c208.loggy.repository.AcceptedBranchRepository;
import com.c208.loggy.repository.DecisionRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DecisionGenerateWorker {
    private final DecisionRecordRepository decisionRecordRepository;
    private final DecisionStatusRedisService decisionStatusRedisService; // 네가 만든 RedisService
    private final FastApiClient fastApiClient;
    private final BranchService branchService;
    private final AcceptedBranchRepository acceptedBranchRepository;
    @Transactional
    public void generate(Long decisionRecordId) {
        // 1) 상태 PROCESSING
        decisionStatusRedisService.setProcessing(decisionRecordId);

        try {
            // 2) decisionRecord 조회
            DecisionRecord dr = decisionRecordRepository.findById(decisionRecordId)
                    .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_RECORD_NOT_FOUND));
            Long prId = dr.getPrId();
            //채택된 의견들 가지고오기
            List<AcceptedBranch> acceptedBranches = acceptedBranchRepository.findByPrId(prId);
            List<Chat> commitChats = acceptedBranches.stream().map(
                    ab -> branchService.getBranchChats(ab.getBranchId())
            ).flatMap(List::stream).collect(Collectors.toList());
            // 3) FastAPI payload 구성
            AiDecisionRequest payload = new AiDecisionRequest(
                    commitChats,
                    dr.getIssueTitle(),
                    dr.getAcceptedBranches()
            );

            // 4) FastAPI 호출
            String summary = fastApiClient.generateDecision(payload);

            // 5) DB 저장
            dr.setAiCommitSummary(summary);
            // JPA면 dirty checking으로 save 생략 가능하지만, 명시해도 OK
            decisionRecordRepository.save(dr);

            // 6) 상태 COMPLETED
            decisionStatusRedisService.setCompleted(decisionRecordId);

        } catch (Exception e) {
            // 7) 실패 처리
            decisionStatusRedisService.setFailed(decisionRecordId, e.getMessage());
        }
    }
}
