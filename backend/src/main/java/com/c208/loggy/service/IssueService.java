package com.c208.loggy.service;

import com.c208.loggy.dto.response.DecisionRecordResponseDto;

public interface IssueService {

    public DecisionRecordResponseDto getDecisionRecord(Long issueId);
}
