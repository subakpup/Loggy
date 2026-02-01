package com.c208.loggy.dto.response;

import com.c208.loggy.entity.branch.Branch;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BranchListResponse {
    private Long id;
    private String name;
    private String status;
    private String description;
    private CreatorResponse createdBy;
    private int commitCount;

    public static BranchListResponse from(Branch branch, int commitCount) {
        return BranchListResponse.builder()
                .id(branch.getId())
                .name(branch.getName())
                .status(branch.getStatus().name())
                .description(branch.getDescription())
                .createdBy(CreatorResponse.builder()
                        .id(branch.getCreatedBy())
                        .displayName("User" + branch.getCreatedBy())
                        .build())
                .commitCount(commitCount)
                .build();
    }
}
