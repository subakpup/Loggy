package com.c208.loggy.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DecisionStatusResponse {
    private Long issueId;
    private Long decisionRecordId;
    private String status;       // NOT_STARTED / PENDING / PROCESSING / COMPLETED / FAILED / UNKNOWN
    private boolean ready;       // status == COMPLETED
    private String errorMessage; // FAILED일 때만
}
