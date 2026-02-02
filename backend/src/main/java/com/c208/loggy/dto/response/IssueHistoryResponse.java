package com.c208.loggy.dto.response;

import com.c208.loggy.type.ChatType;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Builder
@Getter
@Setter
@AllArgsConstructor
public class IssueHistoryResponse {
    private DecisionRecordResponseDto decisionRecord;
    private List<CommitChat> commitChats;

    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CommitChat {
        private Long id;
        private String userName;
        private ChatType chatType;
        private String content;
        private LocalDateTime sendAt;

    }



}
