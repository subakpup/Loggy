package com.c208.loggy.service;

import com.c208.loggy.dto.response.NotificationReadResponse;
import com.c208.loggy.dto.response.NotificationResponse;
import com.c208.loggy.dto.request.NotificationCreateCommand;
import com.c208.loggy.type.NotificationRefType;
import com.c208.loggy.type.NotificationType;

import java.util.List;

public interface NotificationService {
    NotificationResponse create(NotificationCreateCommand command);
    List<NotificationResponse> findByUserId(Long userId, int limit);
    NotificationReadResponse markAsRead(Long notificationId, Long userId);
    void delete(Long notificationId, Long userId);
    int markAllAsRead(Long userId);
    int deleteAll(Long userId);
    int countUnread(Long userId);

    // ============================================
    // 타입 및 참조 정보로 알림 삭제
    // ============================================
    /**
     * 특정 타입 및 참조 정보로 알림 삭제
     * - 초대 취소 등에서 관련 알림 정리 시 사용
     */
    int deleteByTypeAndRef(NotificationType type, NotificationRefType refType,
                           Long refId, Long refDetailId);

    /**
     * refDetailId가 NULL인 알림 삭제
     */
    int deleteByTypeAndRefWithNullDetail(NotificationType type, NotificationRefType refType,
                                         Long refId);

    int deleteByUserIdAndTypeAndRefDetailId(Long userId, NotificationType type, Long refDetailId);
}
