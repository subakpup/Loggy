package com.c208.loggy.dto.meeting.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;
import java.util.List;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MeetingCreateRequest {

    @NotBlank(message = "회의 이름은 필수입니다")
    private String name;

    @NotEmpty(message = "참여자는 1명 이상이어야 합니다")
    private List<Long> participantIds;
}
