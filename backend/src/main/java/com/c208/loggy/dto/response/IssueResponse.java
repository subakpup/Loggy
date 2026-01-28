package com.c208.loggy.dto.response;

import com.c208.loggy.entity.issue.Issue;
import lombok.*;

@Getter
@Builder
public class IssueResponse {
    private Long id;
    private String name;
    private String status;

    public static IssueResponse from(Issue issue) {
        return IssueResponse.builder()
                .id(issue.getId())
                .name(issue.getIssueName())
                .status(issue.getStatus().name())
                .build();
    }
}
