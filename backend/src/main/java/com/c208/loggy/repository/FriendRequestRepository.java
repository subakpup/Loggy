package com.c208.loggy.repository;

import com.c208.loggy.entity.friend.FriendRequest;
import com.c208.loggy.type.FriendRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** 친구 요청 Repository */
public interface FriendRequestRepository extends JpaRepository<FriendRequest, Long> {

    /** 발신자, 수신자, 상태로 친구 요청 단건 조회 */
    Optional<FriendRequest> findByRequestSenderIdAndRequestReceiverIdAndStatus(
            Long requestSenderId, Long requestReceiverId, FriendRequestStatus status);

    /** 수신자 기준 특정 상태의 친구 요청 목록 조회 (받은 요청 목록용) */
    List<FriendRequest> findByRequestReceiverIdAndStatus(Long requestReceiverId, FriendRequestStatus status);

    /** 발신자 기준 특정 상태의 친구 요청 목록 조회 (보낸 요청 목록용) */
    List<FriendRequest> findByRequestSenderIdAndStatus(Long requestSenderId, FriendRequestStatus status);

    /** 발신자→수신자 방향의 특정 상태 요청 존재 여부 확인 (중복 요청 방지용) */
    boolean existsByRequestSenderIdAndRequestReceiverIdAndStatus(
            Long requestSenderId, Long requestReceiverId, FriendRequestStatus status);
}
