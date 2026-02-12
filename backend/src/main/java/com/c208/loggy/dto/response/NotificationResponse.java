package com.c208.loggy.dto.response;

import com.c208.loggy.entity.Notification;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class NotificationResponse {
    private Long id;
    private String type;
    private String title;
    private String body;
    private Boolean isRead;
    private String refType;
    private Long refId;
    private Long refDetailId;
    private Long teamId;
    private LocalDateTime createdAt;

    public static NotificationResponse from(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .type(notification.getType().name())
                .title(notification.getTitle())
                .body(notification.getBody())
                .isRead(notification.getIsRead())
                .refType(notification.getRefType() != null ? notification.getRefType().name() : null)
                .refId(notification.getRefId())
                .refDetailId(notification.getRefDetailId())
                .teamId(notification.getTeamId())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
