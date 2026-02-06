package com.c208.loggy.service;

import com.c208.loggy.dto.response.DashboardSummaryResponse;

public interface DashboardService {
    DashboardSummaryResponse getSummary(Long userId);
}
