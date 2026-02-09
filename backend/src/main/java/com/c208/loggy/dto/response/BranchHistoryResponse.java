package com.c208.loggy.dto.response;

import com.c208.loggy.type.ReviewStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Builder
@AllArgsConstructor
@Getter
@Setter
public class BranchHistoryResponse {
    private List<CommitChatResponse> commitChats;
    private ProposalHistoryDto proposal;

    /**
     * History용 PR 정보 DTO
     */
    @Getter
    @Builder
    @AllArgsConstructor
    public static class ProposalHistoryDto {
        private Long id;
        private String title;
        private String creatorName;
        private List<String> prReason;
        private LocalDateTime createdAt;
        private ReviewHistoryDto review;
    }

    /**
     * History용 Review 정보 DTO
     */
    @Getter
    @Builder
    @AllArgsConstructor
    public static class ReviewHistoryDto {
        private Long id;
        private ReviewStatus status;
        private String comment;
        private String reviewerName;
        private LocalDateTime createdAt;
    }
}
