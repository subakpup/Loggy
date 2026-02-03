package com.c208.loggy.service;

import com.c208.loggy.dto.request.BranchCreateRequest;
import com.c208.loggy.dto.response.BranchDetailResponse;
import com.c208.loggy.dto.response.BranchListResponse;
import com.c208.loggy.dto.response.BranchResponse;
import com.c208.loggy.entity.Chat;

import java.util.List;

public interface BranchService {
    BranchResponse create(Long issueId, Long userId, BranchCreateRequest request);
    List<BranchListResponse> findByIssueId(Long issueId, Long userId);
    BranchDetailResponse findById(Long branchId, Long userId);
    void join(Long branchId, Long userId);
    List<Chat> getBranchChats(Long branchId);
    void accept(Long branchId);
    void reject(Long branchId);
}
