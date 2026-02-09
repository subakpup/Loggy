package com.c208.loggy.dto.response;

import lombok.*;

@Getter
@Builder
public class MeetingStatusResponse {
    private int openIssues;
    private int inReviewIssues;
    private int closedIssues;
}
