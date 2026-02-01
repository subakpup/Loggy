package com.c208.loggy.repository;

import com.c208.loggy.entity.friend.Friendship;
import com.c208.loggy.entity.friend.FriendshipId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/** 친구 관계 Repository (복합키: user_id, friend_id) */
public interface FriendshipRepository extends JpaRepository<Friendship, FriendshipId> {

    /** 특정 사용자가 포함된 모든 친구 관계 조회 (친구 목록용) */
    @Query("SELECT f FROM Friendship f WHERE f.userId = :userId OR f.friendId = :userId")
    List<Friendship> findAllByUserId(@Param("userId") Long userId);

    /** 정렬된 ID로 친구 관계 존재 여부 확인 (user_id < friend_id 순서) */
    @Query("SELECT CASE WHEN COUNT(f) > 0 THEN true ELSE false END FROM Friendship f " +
            "WHERE (f.userId = :smallId AND f.friendId = :largeId)")
    boolean existsByOrderedIds(@Param("smallId") Long smallId, @Param("largeId") Long largeId);

    /** 친구 관계 삭제 */
    void deleteByUserIdAndFriendId(Long userId, Long friendId);
}
