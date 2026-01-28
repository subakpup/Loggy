package com.c208.loggy.entity.meeting;

import lombok.*;
import java.io.Serializable;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class MeetingMemberId implements Serializable {
    private Long meetingId;
    private Long userId;
}
