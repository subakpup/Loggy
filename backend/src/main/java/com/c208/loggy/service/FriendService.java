package com.c208.loggy.service;

import com.c208.loggy.dto.request.FriendRequestCreateDto;
import com.c208.loggy.dto.request.FriendRequestRespondDto;
import com.c208.loggy.dto.response.FriendListResponse;
import com.c208.loggy.dto.response.FriendRequestResponse;

import java.util.List;

/** 친구 관리 서비스 인터페이스 */
public interface FriendService {

    /** 친구 요청 전송. 상대가 이미 나에게 PENDING 요청을 보낸 경우 자동 수락 */
    FriendRequestResponse sendRequest(Long senderId, FriendRequestCreateDto request);

    /** 받은 친구 요청에 대해 수락 또는 거절 */
    void respondRequest(Long receiverId, Long senderId, FriendRequestRespondDto request);

    /** 보낸 친구 요청 취소 */
    void cancelRequest(Long senderId, Long receiverId);

    /** 받은 친구 요청 목록 조회 (PENDING 상태만) */
    List<FriendRequestResponse> getReceivedRequests(Long userId);

    /** 보낸 친구 요청 목록 조회 (PENDING 상태만) */
    List<FriendRequestResponse> getSentRequests(Long userId);

    /** 친구 목록 조회 */
    List<FriendListResponse> getFriends(Long userId);

    /** 친구 삭제 */
    void deleteFriend(Long userId, Long friendId);
}
