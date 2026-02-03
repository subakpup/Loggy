package com.c208.loggy.dto.response;

import com.c208.loggy.type.BranchStatus;
import com.c208.loggy.type.IssueStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class GitGraphResponse {
    private MeetingDto meeting;
    private List<IssueNodeDto> issues = new ArrayList<>();

    /* ===================== Meeting ===================== */

    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MeetingDto {
        private Long id;
        private String name;
    }

    /* ===================== Issue (Tree Node) ===================== */

    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IssueNodeDto {

        private Long id;
        private String name;
        private IssueStatus status;
        private Long parentIssueId;

        private List<IssueNodeDto> children = new ArrayList<>();
        private List<BranchDto> branches = new ArrayList<>();

        /* 편의 메서드 */
        public void addChild(IssueNodeDto child) {
            this.children.add(child);
        }

        public void addBranch(BranchDto branch) {
            this.branches.add(branch);
        }
    }

    /* ===================== Branch ===================== */

    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BranchDto {
        private Long id;
        private String name;
        private BranchStatus status;
        private LocalDateTime createdAt;
    }
}
