package com.c208.loggy.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Builder
@Getter
@AllArgsConstructor
public class DecisionRecordResponseDto {
    private Long id;
    private String issueName;
    private List<String> routes;
    private String decider;
    private List<String> decisionOpinion;
    private String decisionReason;
    private List<String> prReason;
    private List<String> todos;
    private String aiCommitSummary;
    private LocalDateTime createdAt;

}
