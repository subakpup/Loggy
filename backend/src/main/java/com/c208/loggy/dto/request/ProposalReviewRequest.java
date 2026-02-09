package com.c208.loggy.dto.request;

import com.c208.loggy.type.ReviewStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ProposalReviewRequest {
    private ReviewStatus status;
    private String comment;
}
