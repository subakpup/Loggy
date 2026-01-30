package com.c208.loggy.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Builder
@Getter
@AllArgsConstructor
public class DecisionRecordResponseDto {
    private Long id;
    private String issueName;
    private String routes;
    private String decider;
    private String[] decisionOpinion;
    private String decisionReason;
    private String[] prReason;
    private String[] todos;
    private String aiCommitSummary;
    private LocalDateTime createdAt;

}
