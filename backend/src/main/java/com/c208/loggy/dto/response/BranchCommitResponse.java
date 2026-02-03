package com.c208.loggy.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * 안건 상세 조회 시 브랜치별 커밋 내역을 담는 응답 DTO.
 * API Spec: GET /api/v1/issues/{issueId} → data.branches[]
 */
@Getter
@Builder
public class BranchCommitResponse {
    private Long id;
    private String name;
    private List<CommitResponse> commits;

    /**
     * 브랜치에 속한 개별 커밋(태그된 핵심 발언) 응답.
     * chats 테이블에서 scopeType=BRANCH인 레코드에 해당한다.
     */
    @Getter
    @Builder
    public static class CommitResponse {
        private Long id;
        private String content;
        private String chatType;
    }
}
