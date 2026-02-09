package com.c208.loggy.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Builder
@Getter
@Setter
@AllArgsConstructor
public class IssueHistoryResponse {
    private DecisionRecordResponseDto decisionRecord;
    private List<CommitChatResponse> commitChats;



}
