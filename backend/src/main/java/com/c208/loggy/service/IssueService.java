package com.c208.loggy.service;

import com.c208.loggy.dto.request.*;
import com.c208.loggy.dto.response.*;

import java.util.List;

public interface IssueService {
    DecisionRecordResponseDto getDecisionRecord(Long issueId, Long userId);
    IssueResponse create(Long meetingId, Long userId, IssueCreateRequest request);
    List<IssueListResponse> findByMeetingId(Long meetingId, Long userId);
    IssueDetailResponse findById(Long issueId, Long userId);
    SubIssueResponse createSubIssue(Long issueId, Long userId, SubIssueCreateRequest request);
    IssueDetailResponse update(Long issueId, Long userId, IssueUpdateRequest request);
    void reopen(Long issueId, Long userId);
}
