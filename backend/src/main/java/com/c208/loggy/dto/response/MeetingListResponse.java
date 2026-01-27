package com.c208.loggy.dto.response;

import com.c208.loggy.entity.meeting.Meeting;
import lombok.*;

@Getter
@Builder
public class MeetingListResponse {
    private Long id;
    private Long ownerId;
    private String name;
    private String status;
    private int participantCount;

    public static MeetingListResponse from(Meeting meeting, int participantCount) {
        return MeetingListResponse.builder()
                .id(meeting.getId())
                .ownerId(meeting.getOwner())
                .name(meeting.getName())
                .status(meeting.getStatus().name())
                .participantCount(participantCount)
                .build();
    }
}
