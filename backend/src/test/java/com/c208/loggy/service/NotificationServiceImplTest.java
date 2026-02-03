package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.entity.Notification;
import com.c208.loggy.repository.NotificationRepository;
import com.c208.loggy.type.NotificationRefType;
import com.c208.loggy.type.NotificationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @InjectMocks
    private NotificationServiceImpl notificationService;

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private NotificationPublisher notificationPublisher;

    // 알림 읽음 처리: 알림이 없으면 NOTIFICATION_NOT_FOUND
    @Test
    void markAsRead_NotFound_ThrowsException() {
        when(notificationRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.markAsRead(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.NOTIFICATION_NOT_FOUND);
    }

    // 알림 읽음 처리: 소유자가 아니면 NOTIFICATION_ACCESS_DENIED
    @Test
    void markAsRead_AccessDenied_ThrowsException() {
        Notification notification = mockNotification(2L);
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));

        assertThatThrownBy(() -> notificationService.markAsRead(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.NOTIFICATION_ACCESS_DENIED);
    }

    // 알림 삭제: 알림이 없으면 NOTIFICATION_NOT_FOUND
    @Test
    void delete_NotFound_ThrowsException() {
        when(notificationRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.delete(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.NOTIFICATION_NOT_FOUND);
    }

    // 알림 삭제: 소유자가 아니면 NOTIFICATION_ACCESS_DENIED
    @Test
    void delete_AccessDenied_ThrowsException() {
        Notification notification = mockNotification(2L);
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));

        assertThatThrownBy(() -> notificationService.delete(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.NOTIFICATION_ACCESS_DENIED);
    }

    private Notification mockNotification(Long userId) {
        return Notification.builder()
                .userId(userId)
                .type(NotificationType.REOPEN)
                .title("title")
                .body("body")
                .refType(NotificationRefType.REPO)
                .refId(1L)
                .refDetailId(1L)
                .build();
    }
}
