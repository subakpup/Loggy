package com.c208.loggy.service;

import com.c208.loggy.dto.response.GitGraphResponse;

public interface HistoryService {
    public GitGraphResponse getGitGraph(Long meetingId, Long userId);
}
