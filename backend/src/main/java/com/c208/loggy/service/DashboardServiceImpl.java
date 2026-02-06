package com.c208.loggy.service;

import com.c208.loggy.dto.response.DashboardSummaryResponse;
import com.c208.loggy.repository.DashboardStatsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final DashboardStatsRepository dashboardStatsRepository;

    @Override
    public DashboardSummaryResponse getSummary(Long userId) {
        int openIssueCount = dashboardStatsRepository.countOpenIssuesForMeetingMember(userId);
        int pendingReviewCount = dashboardStatsRepository.countPendingProposalsForMaintainer(userId);
        return DashboardSummaryResponse.builder()
                .openIssueCount(openIssueCount)
                .pendingReviewCount(pendingReviewCount)
                .build();
    }
}
