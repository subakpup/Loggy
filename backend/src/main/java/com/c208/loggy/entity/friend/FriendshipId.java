package com.c208.loggy.entity.friend;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Friendship 엔티티의 복합키 클래스 (@IdClass용)
 * JPA에서 복합 PK를 사용하기 위해 Serializable을 구현해야 한다.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class FriendshipId implements Serializable {
    private Long userId;
    private Long friendId;
}
