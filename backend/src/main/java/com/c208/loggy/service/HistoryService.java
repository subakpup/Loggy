package com.c208.loggy.service;

import com.c208.loggy.dto.response.BranchHistoryResponse;
import com.c208.loggy.dto.response.GitGraphResponse;
import com.c208.loggy.dto.response.IssueHistoryResponse;

public interface HistoryService {
    public GitGraphResponse getGitGraph(Long meetingId, Long userId);

    IssueHistoryResponse getIssueHistory(Long issueId, Long userId);

    BranchHistoryResponse getBranchHistory(Long branchId, Long userId);
}
