package com.c208.loggy.dto.response;

import com.c208.loggy.entity.meeting.Meeting;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Builder
public class MeetingResponse {
    private Long id;
    private Long ownerId;
    private String name;
    private String status;
    private LocalDateTime createdAt;

    public static MeetingResponse from(Meeting meeting) {
        return MeetingResponse.builder()
                .id(meeting.getId())
                .ownerId(meeting.getOwner())
                .name(meeting.getName())
                .status(meeting.getStatus().name())
                .createdAt(meeting.getCreatedAt())
                .build();
    }
}
