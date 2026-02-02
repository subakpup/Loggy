package com.c208.loggy.service;

import com.c208.loggy.dto.response.NotificationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WebSocketNotificationPublisher implements NotificationPublisher {

    private static final String DESTINATION_PATTERN = "/sub/notifications/%d";

    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public void send(Long userId, NotificationResponse payload) {
        if (userId == null) {
            return;
        }
        String destination = String.format(DESTINATION_PATTERN, userId);
        messagingTemplate.convertAndSend(destination, payload);
    }
}
