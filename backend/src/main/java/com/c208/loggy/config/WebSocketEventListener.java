package com.c208.loggy.config;

import com.c208.loggy.dto.response.UserStatusEventResponse;
import com.c208.loggy.entity.User;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.UserStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;

/**
 * WebSocket 연결/해제 이벤트 리스너
 * - 연결 시 사용자 상태를 ONLINE으로 변경
 * - 연결 해제 시 사용자 상태를 OFFLINE으로 변경
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketEventListener {

    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final TransactionTemplate transactionTemplate;

    @EventListener
    public void handleSessionConnect(SessionConnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal principal = accessor.getUser();

        if (principal != null) {
            try {
                Long userId = Long.parseLong(principal.getName());
                updateUserStatus(userId, UserStatus.ONLINE);
                log.info("WebSocket 연결: userId={}", userId);
            } catch (NumberFormatException e) {
                log.warn("WebSocket 연결: userId 파싱 실패 - {}", principal.getName());
            }
        }
    }

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal principal = accessor.getUser();

        if (principal != null) {
            try {
                Long userId = Long.parseLong(principal.getName());
                updateUserStatus(userId, UserStatus.OFFLINE);
                log.info("WebSocket 연결 해제: userId={}", userId);
            } catch (NumberFormatException e) {
                log.warn("WebSocket 연결 해제: userId 파싱 실패 - {}", principal.getName());
            }
        }
    }

    private void updateUserStatus(Long userId, UserStatus status) {
        transactionTemplate.executeWithoutResult(txStatus -> {
            userRepository.findById(userId).ifPresent(user -> {
                user.updateStatus(status);
                broadcastUserStatusChange(user);
            });
        });
    }

    private void broadcastUserStatusChange(User user) {
        try {
            UserStatusEventResponse response = UserStatusEventResponse.builder()
                    .userId(user.getId())
                    .status(user.getStatus().name())
                    .displayName(user.getDisplayName())
                    .build();
            messagingTemplate.convertAndSend("/sub/users/status", response);
            log.debug("사용자 상태 브로드캐스트: userId={}, status={}", user.getId(), user.getStatus());
        } catch (Exception e) {
            log.warn("사용자 상태 브로드캐스트 실패: userId={}", user.getId(), e);
        }
    }
}
