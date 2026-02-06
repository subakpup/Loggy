package com.c208.loggy.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DashboardSummaryResponse {
    private int openIssueCount;
    private int pendingReviewCount;
}
