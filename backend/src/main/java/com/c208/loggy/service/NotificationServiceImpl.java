package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.NotificationCreateCommand;
import com.c208.loggy.dto.response.NotificationReadResponse;
import com.c208.loggy.dto.response.NotificationResponse;
import com.c208.loggy.entity.Notification;
import com.c208.loggy.entity.meeting.Meeting;
import com.c208.loggy.repository.MeetingRepository;
import com.c208.loggy.repository.NotificationRepository;
import com.c208.loggy.type.NotificationRefType;
import com.c208.loggy.type.NotificationType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationPublisher notificationPublisher;
    private final MeetingRepository meetingRepository;

    /**
     * Create notification and publish via WebSocket.
     */
    @Override
    @Transactional
    public NotificationResponse create(NotificationCreateCommand command) {
        Notification notification = Notification.builder()
                .userId(command.getUserId())
                .type(command.getType())
                .title(command.getTitle())
                .body(command.getBody())
                .refType(command.getRefType())
                .refId(command.getRefId())
                .refDetailId(command.getRefDetailId())
                .build();
        notificationRepository.save(notification);

        Long teamId = resolveTeamId(notification);
        NotificationResponse response = NotificationResponse.from(notification, teamId);
        notificationPublisher.send(command.getUserId(), response);
        return response;
    }

    @Override
    public List<NotificationResponse> findByUserId(Long userId, int limit) {
        int size = Math.min(Math.max(limit, 1), 100);
        Pageable pageable = PageRequest.of(0, size);
        List<Notification> notifications = notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId, pageable);

        // Batch-resolve teamIds from meetingRepository to avoid N+1
        Set<Long> meetingIds = notifications.stream()
                .filter(n -> n.getRefType() != null && n.getRefType() != NotificationRefType.TEAM && n.getRefId() != null)
                .map(Notification::getRefId)
                .collect(Collectors.toSet());

        Map<Long, Long> meetingTeamIdMap = meetingIds.isEmpty()
                ? Map.of()
                : meetingRepository.findAllById(meetingIds).stream()
                        .collect(Collectors.toMap(Meeting::getId, Meeting::getTeamId));

        return notifications.stream()
                .map(n -> {
                    Long teamId = resolveTeamIdFromMap(n, meetingTeamIdMap);
                    return NotificationResponse.from(n, teamId);
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public NotificationReadResponse markAsRead(Long notificationId, Long userId) {
        Notification notification = getNotificationWithOwnerCheck(notificationId, userId);
        notification.markAsRead();
        return NotificationReadResponse.builder()
                .id(notification.getId())
                .isRead(notification.getIsRead())
                .readAt(notification.getReadAt())
                .build();
    }

    @Override
    @Transactional
    public void delete(Long notificationId, Long userId) {
        Notification notification = getNotificationWithOwnerCheck(notificationId, userId);
        notificationRepository.delete(notification);
    }

    @Override
    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllAsReadByUserId(userId, LocalDateTime.now());
    }

    @Override
    @Transactional
    public int deleteAll(Long userId) {
        return notificationRepository.deleteByUserId(userId);
    }

    @Override
    public int countUnread(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    private Notification getNotificationWithOwnerCheck(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new CustomException(ErrorCode.NOTIFICATION_NOT_FOUND));
        if (!notification.getUserId().equals(userId)) {
            throw new CustomException(ErrorCode.NOTIFICATION_ACCESS_DENIED);
        }
        return notification;
    }

    // ============================================
    // 타입 및 참조 정보로 알림 삭제
    // ============================================
    @Override
    @Transactional
    public int deleteByTypeAndRef(NotificationType type, NotificationRefType refType,
                                  Long refId, Long refDetailId) {
        return notificationRepository.deleteByTypeAndRef(type, refType, refId, refDetailId);
    }

    @Override
    @Transactional
    public int deleteByTypeAndRefWithNullDetail(NotificationType type, NotificationRefType refType,
                                                Long refId) {
        return notificationRepository.deleteByTypeAndRefWithNullDetail(type, refType, refId);
    }

    @Override
    @Transactional
    public int deleteByUserIdAndTypeAndRefDetailId(Long userId, NotificationType type, Long refDetailId) {
        return notificationRepository.deleteByUserIdAndTypeAndRefDetailId(userId, type, refDetailId);
    }

    /**
     * Resolve teamId for a single notification (used during create).
     */
    private Long resolveTeamId(Notification notification) {
        if (notification.getRefType() == null || notification.getRefId() == null) {
            return null;
        }
        if (notification.getRefType() == NotificationRefType.TEAM) {
            return notification.getRefId();
        }
        // REPO or PR: refId is meetingId
        return meetingRepository.findById(notification.getRefId())
                .map(Meeting::getTeamId)
                .orElse(null);
    }

    /**
     * Resolve teamId using pre-fetched meeting map (batch, used during findByUserId).
     */
    private Long resolveTeamIdFromMap(Notification notification, Map<Long, Long> meetingTeamIdMap) {
        if (notification.getRefType() == null || notification.getRefId() == null) {
            return null;
        }
        if (notification.getRefType() == NotificationRefType.TEAM) {
            return notification.getRefId();
        }
        return meetingTeamIdMap.get(notification.getRefId());
    }
}
