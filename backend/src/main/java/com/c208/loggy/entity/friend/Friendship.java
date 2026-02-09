package com.c208.loggy.entity.friend;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 친구 관계 엔티티 (friendships 테이블)
 * 복합키(user_id, friend_id)를 사용하며, DB CHECK 제약에 맞게 user_id < friend_id를 보장한다.
 */
@Entity
@Table(name = "friendships")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@IdClass(FriendshipId.class)
public class Friendship {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Id
    @Column(name = "friend_id")
    private Long friendId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Builder
    public Friendship(Long userId, Long friendId) {
        // CHECK 제약: user_id < friend_id 보장
        if (userId < friendId) {
            this.userId = userId;
            this.friendId = friendId;
        } else {
            this.userId = friendId;
            this.friendId = userId;
        }
        this.createdAt = LocalDateTime.now();
    }
}
