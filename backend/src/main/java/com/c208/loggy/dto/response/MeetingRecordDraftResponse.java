package com.c208.loggy.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Builder
@Getter
@Setter
public class MeetingRecordDraftResponse {
    private String content;
}
