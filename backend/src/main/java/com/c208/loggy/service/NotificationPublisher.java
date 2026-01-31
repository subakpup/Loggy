package com.c208.loggy.service;

import com.c208.loggy.dto.response.NotificationResponse;

public interface NotificationPublisher {
    void send(Long userId, NotificationResponse payload);
}
