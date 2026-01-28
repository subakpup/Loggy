package com.c208.loggy.dto.response;

import com.c208.loggy.entity.issue.Issue;
import lombok.*;

@Getter
@Builder
public class SubIssueResponse {
    private Long id;
    private Long parentIssueId;
    private String name;
    private String status;

    public static SubIssueResponse from(Issue issue) {
        return SubIssueResponse.builder()
                .id(issue.getId())
                .parentIssueId(issue.getParentIssue())
                .name(issue.getIssueName())
                .status(issue.getStatus().name())
                .build();
    }
}
