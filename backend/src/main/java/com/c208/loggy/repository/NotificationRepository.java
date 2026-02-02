package com.c208.loggy.repository;

import com.c208.loggy.entity.Notification;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.c208.loggy.type.NotificationRefType;
import com.c208.loggy.type.NotificationType;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Notification n SET n.isRead = true, n.readAt = :now WHERE n.userId = :userId AND n.isRead = false")
    int markAllAsReadByUserId(@Param("userId") Long userId, @Param("now") LocalDateTime now);

    int deleteByUserId(Long userId);

    int countByUserIdAndIsReadFalse(Long userId);

    // ============================================
    // 타입 및 참조 정보로 알림 삭제
    // ============================================
    /**
     * 특정 타입 및 참조 정보로 알림 삭제
     * - 초대 취소, 회의 삭제 등에서 관련 알림 정리 시 사용
     *
     * @param type 알림 타입 (TEAM_INVITE, MEETING_INVITE 등)
     * @param refType 참조 타입 (TEAM, REPO 등)
     * @param refId 참조 ID (teamId, meetingId 등)
     * @param refDetailId 상세 참조 ID (inviteId 등)
     * @return 삭제된 알림 개수
     */
    @Modifying(clearAutomatically = true)
    @Query("""
        DELETE FROM Notification n
        WHERE n.type = :type
          AND n.refType = :refType
          AND n.refId = :refId
          AND n.refDetailId = :refDetailId
    """)
    int deleteByTypeAndRef(
            @Param("type") NotificationType type,
            @Param("refType") NotificationRefType refType,
            @Param("refId") Long refId,
            @Param("refDetailId") Long refDetailId
    );

    /**
     * refDetailId가 NULL인 알림 삭제 (회의 초대 등)
     */
    @Modifying(clearAutomatically = true)
    @Query("""
        DELETE FROM Notification n
        WHERE n.type = :type
          AND n.refType = :refType
          AND n.refId = :refId
          AND n.refDetailId IS NULL
    """)
    int deleteByTypeAndRefWithNullDetail(
            @Param("type") NotificationType type,
            @Param("refType") NotificationRefType refType,
            @Param("refId") Long refId
    );

    @Modifying(clearAutomatically = true)
    @Query("""
        DELETE FROM Notification n
        WHERE n.userId = :userId
          AND n.type = :type
          AND n.refDetailId = :refDetailId
    """)
    int deleteByUserIdAndTypeAndRefDetailId(
            @Param("userId") Long userId,
            @Param("type") NotificationType type,
            @Param("refDetailId") Long refDetailId
    );
}
