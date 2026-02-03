package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.NotificationCreateCommand;
import com.c208.loggy.dto.response.NotificationReadResponse;
import com.c208.loggy.dto.response.NotificationResponse;
import com.c208.loggy.entity.Notification;
import com.c208.loggy.repository.NotificationRepository;
import com.c208.loggy.type.NotificationRefType;
import com.c208.loggy.type.NotificationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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

    // 알림 생성: 저장 및 publisher 호출
    @Test
    void create_Success_PersistsAndPublishes() {
        NotificationCreateCommand command = NotificationCreateCommand.builder()
                .userId(1L)
                .type(NotificationType.REOPEN)
                .title("title")
                .body("body")
                .refType(NotificationRefType.REPO)
                .refId(1L)
                .refDetailId(2L)
                .build();
        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NotificationResponse response = notificationService.create(command);

        assertThat(response.getType()).isEqualTo(NotificationType.REOPEN.name());
        verify(notificationPublisher, times(1)).send(eq(1L), any(NotificationResponse.class));
    }

    // 알림 목록 조회: limit clamp 적용
    @Test
    void findByUserId_Success_ClampsLimit() {
        when(notificationRepository.findByUserIdOrderByCreatedAtDesc(eq(1L), any(Pageable.class)))
                .thenReturn(List.of(mockNotification(1L)));

        notificationService.findByUserId(1L, 1000);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(notificationRepository).findByUserIdOrderByCreatedAtDesc(eq(1L), captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
    }

    // 알림 읽음 처리: readAt 업데이트
    @Test
    void markAsRead_Success_UpdatesReadAt() {
        Notification notification = mockNotification(1L);
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));

        NotificationReadResponse response = notificationService.markAsRead(1L, 1L);

        assertThat(response.getIsRead()).isTrue();
        assertThat(response.getReadAt()).isNotNull();
    }

    // 알림 삭제: 삭제 호출
    @Test
    void delete_Success_RemovesNotification() {
        Notification notification = mockNotification(1L);
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));

        notificationService.delete(1L, 1L);

        verify(notificationRepository, times(1)).delete(notification);
    }

    // 알림 전체 읽음: 업데이트 건수 반환
    @Test
    void markAllAsRead_Success_ReturnsCount() {
        when(notificationRepository.markAllAsReadByUserId(eq(1L), any())).thenReturn(3);

        int count = notificationService.markAllAsRead(1L);

        assertThat(count).isEqualTo(3);
    }

    // 알림 전체 삭제: 삭제 건수 반환
    @Test
    void deleteAll_Success_ReturnsCount() {
        when(notificationRepository.deleteByUserId(1L)).thenReturn(2);

        int count = notificationService.deleteAll(1L);

        assertThat(count).isEqualTo(2);
    }

    // 읽지 않은 알림 수: count 반환
    @Test
    void countUnread_Success_ReturnsCount() {
        when(notificationRepository.countByUserIdAndIsReadFalse(1L)).thenReturn(5);

        int count = notificationService.countUnread(1L);

        assertThat(count).isEqualTo(5);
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
