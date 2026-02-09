package com.c208.loggy.dto.response;

import com.c208.loggy.entity.branch.Branch;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class BranchResponse {
    private Long id;
    private String name;
    private String description;
    private String status;
    private CreatorResponse createdBy;
    private LocalDateTime createdAt;
    private int commitCount;

    public static BranchResponse from(Branch branch) {
        return BranchResponse.builder()
                .id(branch.getId())
                .name(branch.getName())
                .description(branch.getDescription())
                .status(branch.getStatus().name())
                .createdBy(CreatorResponse.builder()
                        .id(branch.getCreatedBy())
                        .displayName("User" + branch.getCreatedBy())
                        .build())
                .createdAt(branch.getCreatedAt())
                .commitCount(0)
                .build();
    }
}
