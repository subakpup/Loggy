package com.c208.loggy.dto.response;

import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class IssueDetailResponse {
    private Long id;
    private String name;
    private String detail;
    private String status;
    private Long parentIssueId;
    private MaintainerResponse maintainer;
    private MaintainerResponse createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime closedAt;
    private List<IssueListResponse> subIssues;
}
