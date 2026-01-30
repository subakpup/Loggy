package com.c208.loggy.service;

import com.c208.loggy.dto.response.NotificationReadResponse;
import com.c208.loggy.dto.response.NotificationResponse;
import com.c208.loggy.dto.request.NotificationCreateCommand;

import java.util.List;

public interface NotificationService {
    NotificationResponse create(NotificationCreateCommand command);
    List<NotificationResponse> findByUserId(Long userId, int limit);
    NotificationReadResponse markAsRead(Long notificationId, Long userId);
    void delete(Long notificationId, Long userId);
    int markAllAsRead(Long userId);
    int deleteAll(Long userId);
    int countUnread(Long userId);
}
