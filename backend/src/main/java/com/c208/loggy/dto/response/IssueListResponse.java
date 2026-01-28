package com.c208.loggy.dto.response;

import com.c208.loggy.entity.issue.Issue;
import lombok.*;
import java.util.List;

@Getter
@Builder
public class IssueListResponse {
    private Long id;
    private String name;
    private String status;
    private int branchCount;
    private List<IssueListResponse> subIssues;

    public static IssueListResponse from(Issue issue, int branchCount, List<IssueListResponse> subIssues) {
        return IssueListResponse.builder()
                .id(issue.getId())
                .name(issue.getIssueName())
                .status(issue.getStatus().name())
                .branchCount(branchCount)
                .subIssues(subIssues)
                .build();
    }
}
