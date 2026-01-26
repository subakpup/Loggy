package com.c208.loggy.dto.meeting.response;

import lombok.*;

@Getter
@Builder
public class MeetingStatusResponse {
    private int openIssues;
    private int inReviewIssues;
    private int closedIssues;
}
