package com.c208.loggy.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class BranchDetailResponse {
    private Long id;
    private Long issueId;
    private String name;
    private String description;
    private String status;
    private CreatorResponse createdBy;
    private LocalDateTime createdAt;
    private int commitCount;
}
