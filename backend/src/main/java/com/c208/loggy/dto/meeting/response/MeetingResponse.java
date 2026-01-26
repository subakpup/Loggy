package com.c208.loggy.dto.meeting.response;

import com.c208.loggy.entity.meeting.Meeting;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Builder
public class MeetingResponse {
    private Long id;
    private String name;
    private String status;
    private LocalDateTime createdAt;

    public static MeetingResponse from(Meeting meeting) {
        return MeetingResponse.builder()
                .id(meeting.getId())
                .name(meeting.getName())
                .status(meeting.getStatus().name().toLowerCase())
                .createdAt(meeting.getCreatedAt())
                .build();
    }
}
