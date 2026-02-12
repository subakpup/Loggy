package com.c208.loggy.dto.request;

import com.c208.loggy.type.NotificationRefType;
import com.c208.loggy.type.NotificationType;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NotificationCreateCommand {
    private Long userId;
    private NotificationType type;
    private String title;
    private String body;
    private NotificationRefType refType;
    private Long refId;
    private Long refDetailId;
    private Long teamId;
}
