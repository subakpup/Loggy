package com.c208.loggy.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class NotificationReadResponse {
    private Long id;
    private Boolean isRead;
    private LocalDateTime readAt;
}
