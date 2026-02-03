package com.c208.loggy.dto.request;

import com.c208.loggy.dto.response.CommitChatResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Builder
@Getter
@AllArgsConstructor
public class AiDecisionRequest {
    private List<CommitChatResponse> commitChats;
    private String issueName;
    private String branchName;
}
