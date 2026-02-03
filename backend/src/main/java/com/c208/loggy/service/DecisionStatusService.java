package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.response.DecisionStatusResponse;
import com.c208.loggy.entity.DecisionRecord;
import com.c208.loggy.repository.DecisionRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class DecisionStatusService {
    private final DecisionRecordRepository decisionRecordRepository;
    private final DecisionStatusRedisService decisionStatusRedisService;

    @Transactional(readOnly = true)
    public DecisionStatusResponse getStatusByIssueId(Long issueId) {

        // 1) issue에 대응되는 decisionRecord가 아직 없으면 NOT_STARTED
        DecisionRecord dr = decisionRecordRepository.findByIssueId(issueId).orElseThrow(() -> new CustomException(ErrorCode.ISSUE_RECORD_NOT_FOUND));
        if (dr == null) {
            return DecisionStatusResponse.builder()
                    .issueId(issueId)
                    .decisionRecordId(null)
                    .status("NOT_STARTED")
                    .ready(false)
                    .errorMessage(null)
                    .build();
        }

        Long decisionRecordId = dr.getId();

        // 2) Redis에서 status 조회
        Map<Object, Object> redis = decisionStatusRedisService.getAll(decisionRecordId);
        String status = redis.get("status") == null ? null : redis.get("status").toString();
        String errorMessage = redis.get("errorMessage") == null ? null : redis.get("errorMessage").toString();

        // 3) Redis에 상태가 있으면 그걸 우선
        if (status != null) {
            return DecisionStatusResponse.builder()
                    .issueId(issueId)
                    .decisionRecordId(decisionRecordId)
                    .status(status)
                    .ready("COMPLETED".equals(status))
                    .errorMessage(errorMessage)
                    .build();
        }

        // 4) Redis 키가 없으면 fallback: DB 결과로 판단
        boolean done = dr.getAiCommitSummary() != null && !dr.getAiCommitSummary().trim().isEmpty();
        String fallbackStatus = done ? "COMPLETED" : "UNKNOWN";

        return DecisionStatusResponse.builder()
                .issueId(issueId)
                .decisionRecordId(decisionRecordId)
                .status(fallbackStatus)
                .ready(done)
                .errorMessage(null)
                .build();
    }
}
