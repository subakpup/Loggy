package com.c208.loggy.entity.friend;

import com.c208.loggy.type.FriendRequestStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * 친구 요청 엔티티 (friend_requests 테이블)
 * 사용자 간 친구 요청의 생성, 수락, 거절, 취소 상태를 관리한다.
 */
@Entity
@Table(name = "friend_requests")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FriendRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_sender_id", nullable = false)
    private Long requestSenderId;

    @Column(name = "request_receiver_id", nullable = false)
    private Long requestReceiverId;

    /** PostgreSQL의 friend_request_status ENUM 타입과 매핑 */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "friend_request_status")
    private FriendRequestStatus status = FriendRequestStatus.PENDING;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Builder
    public FriendRequest(Long requestSenderId, Long requestReceiverId, LocalDateTime expiresAt) {
        this.requestSenderId = requestSenderId;
        this.requestReceiverId = requestReceiverId;
        this.status = FriendRequestStatus.PENDING;
        this.createdAt = LocalDateTime.now();
        this.expiresAt = expiresAt;
    }

    /** 요청 수락: 상태를 ACCEPTED로 변경 */
    public void accept() {
        this.status = FriendRequestStatus.ACCEPTED;
        this.respondedAt = LocalDateTime.now();
    }

    /** 요청 거절: 상태를 REJECTED로 변경 */
    public void reject() {
        this.status = FriendRequestStatus.REJECTED;
        this.respondedAt = LocalDateTime.now();
    }

    /** 요청 취소: 발신자가 보낸 요청을 취소 */
    public void cancel() {
        this.status = FriendRequestStatus.CANCELED;
        this.respondedAt = LocalDateTime.now();
    }

    public boolean isPending() {
        return this.status == FriendRequestStatus.PENDING;
    }
}
