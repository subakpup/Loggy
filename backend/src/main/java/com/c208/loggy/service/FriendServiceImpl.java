package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.FriendRequestCreateDto;
import com.c208.loggy.dto.request.FriendRequestRespondDto;
import com.c208.loggy.dto.response.FriendListResponse;
import com.c208.loggy.dto.response.FriendRequestResponse;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.friend.FriendRequest;
import com.c208.loggy.entity.friend.Friendship;
import com.c208.loggy.dto.request.NotificationCreateCommand;
import com.c208.loggy.repository.FriendRequestRepository;
import com.c208.loggy.repository.FriendshipRepository;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.FriendRequestStatus;
import com.c208.loggy.type.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Optional;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 친구 관리 서비스 구현체
 * 클래스 레벨 @Transactional(readOnly = true)로 조회 메서드는 읽기 전용,
 * 쓰기 메서드는 개별 @Transactional로 오버라이드한다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class FriendServiceImpl implements FriendService {

    private final FriendRequestRepository friendRequestRepository;
    private final FriendshipRepository friendshipRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    @Transactional
    public FriendRequestResponse sendRequest(Long senderId, FriendRequestCreateDto request) {
        Long targetUserId = request.getTargetUserId();

        // 자기 자신에게 요청 불가
        if (senderId.equals(targetUserId)) {
            throw new CustomException(ErrorCode.FRIEND_REQUEST_TO_SELF);
        }

        // 대상 사용자 존재 확인
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        // 이미 친구인지 확인
        if (existsFriendship(senderId, targetUserId)) {
            throw new CustomException(ErrorCode.FRIEND_ALREADY_EXISTS);
        }

        // 이미 보낸 PENDING 요청이 있는지 확인
        if (friendRequestRepository.existsByRequestSenderIdAndRequestReceiverIdAndStatus(
                senderId, targetUserId, FriendRequestStatus.PENDING)) {
            throw new CustomException(ErrorCode.FRIEND_REQUEST_ALREADY_EXISTS);
        }

        // 역방향 PENDING 요청이 있으면 자동 수락
        Optional<FriendRequest> reverseRequest = friendRequestRepository
                .findByRequestSenderIdAndRequestReceiverIdAndStatus(
                        targetUserId, senderId, FriendRequestStatus.PENDING);
        if (reverseRequest.isPresent()) {
            User sender = userRepository.findById(senderId)
                    .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
            acceptAndCreateFriendship(reverseRequest.get(), sender.getDisplayName());

            return FriendRequestResponse.from(reverseRequest.get(), target, sender);
        }

        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        FriendRequest friendRequest = FriendRequest.builder()
                .requestSenderId(senderId)
                .requestReceiverId(targetUserId)
                .build();

        friendRequestRepository.save(friendRequest);

        notificationService.create(NotificationCreateCommand.builder()
                .userId(targetUserId)
                .type(NotificationType.FRIEND_REQ)
                .title("친구 요청")
                .body(sender.getDisplayName() + "님이 친구 요청을 보냈습니다")
                .refDetailId(friendRequest.getId())
                .build());

        return FriendRequestResponse.from(friendRequest, sender, target);
    }

    @Override
    @Transactional
    public void respondRequest(Long receiverId, Long senderId, FriendRequestRespondDto request) {
        FriendRequest friendRequest = friendRequestRepository
                .findByRequestSenderIdAndRequestReceiverIdAndStatus(senderId, receiverId, FriendRequestStatus.PENDING)
                .orElseThrow(() -> new CustomException(ErrorCode.FRIEND_REQUEST_NOT_FOUND));

        // 수신자 본인 확인
        if (!friendRequest.getRequestReceiverId().equals(receiverId)) {
            throw new CustomException(ErrorCode.FRIEND_REQUEST_NOT_RECEIVER);
        }

        if (request.getAccept()) {
            User receiver = userRepository.findById(receiverId)
                    .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
            acceptAndCreateFriendship(friendRequest, receiver.getDisplayName());
        } else {
            friendRequest.reject();
        }
    }

    @Override
    @Transactional
    public void cancelRequest(Long senderId, Long receiverId) {
        FriendRequest friendRequest = friendRequestRepository
                .findByRequestSenderIdAndRequestReceiverIdAndStatus(senderId, receiverId, FriendRequestStatus.PENDING)
                .orElseThrow(() -> new CustomException(ErrorCode.FRIEND_REQUEST_NOT_FOUND));

        // 발신자 본인 확인
        if (!friendRequest.getRequestSenderId().equals(senderId)) {
            throw new CustomException(ErrorCode.FRIEND_REQUEST_NOT_SENDER);
        }

        friendRequest.cancel();

        try {
            notificationService.deleteByUserIdAndTypeAndRefDetailId(
                    friendRequest.getRequestReceiverId(),
                    NotificationType.FRIEND_REQ,
                    friendRequest.getId()
            );
        } catch (Exception e) {
            log.warn("Failed to delete friend request notification. senderId={}, receiverId={}, requestId={}",
                    senderId, receiverId, friendRequest.getId(), e);
        }
    }

    @Override
    public List<FriendRequestResponse> getReceivedRequests(Long userId) {
        List<FriendRequest> requests = friendRequestRepository
                .findByRequestReceiverIdAndStatus(userId, FriendRequestStatus.PENDING);

        return toFriendRequestResponses(requests);
    }

    @Override
    public List<FriendRequestResponse> getSentRequests(Long userId) {
        List<FriendRequest> requests = friendRequestRepository
                .findByRequestSenderIdAndStatus(userId, FriendRequestStatus.PENDING);

        return toFriendRequestResponses(requests);
    }

    @Override
    public List<FriendListResponse> getFriends(Long userId) {
        List<Friendship> friendships = friendshipRepository.findAllByUserId(userId);

        // 친구 ID 목록 추출
        List<Long> friendIds = friendships.stream()
                .map(f -> f.getUserId().equals(userId) ? f.getFriendId() : f.getUserId())
                .collect(Collectors.toList());

        if (friendIds.isEmpty()) {
            return List.of();
        }

        List<User> friends = userRepository.findByIdIn(friendIds);

        return friends.stream()
                .map(FriendListResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteFriend(Long userId, Long friendId) {
        // 정렬된 ID로 존재 확인
        Long smallId = Math.min(userId, friendId);
        Long largeId = Math.max(userId, friendId);

        if (!friendshipRepository.existsByOrderedIds(smallId, largeId)) {
            throw new CustomException(ErrorCode.FRIEND_NOT_FOUND);
        }

        friendshipRepository.deleteByUserIdAndFriendId(smallId, largeId);
    }

    /** 친구 요청을 수락하고 friendship 레코드를 생성하는 공통 메서드 (sendRequest 자동 수락, respondRequest 수락 시 공용) */
    private void acceptAndCreateFriendship(FriendRequest friendRequest, String acceptorDisplayName) {
        friendRequest.accept();
        Friendship friendship = Friendship.builder()
                .userId(friendRequest.getRequestSenderId())
                .friendId(friendRequest.getRequestReceiverId())
                .build();
        friendshipRepository.save(friendship);

        // 양쪽 사용자 정보 조회
        User sender = userRepository.findById(friendRequest.getRequestSenderId())
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
        User receiver = userRepository.findById(friendRequest.getRequestReceiverId())
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        // WebSocket: 요청 보낸 사람에게 친구 추가 알림 (수락한 사람 정보)
        Map<String, Object> senderEvent = Map.of(
                "type", "FRIEND_ADDED",
                "userId", sender.getId(),
                "friendId", receiver.getId(),
                "friendDisplayName", receiver.getDisplayName(),
                "friendEmail", receiver.getEmail(),
                "friendStatus", receiver.getStatus().name()
        );
        messagingTemplate.convertAndSend("/sub/friends/" + sender.getId(), senderEvent);

        // WebSocket: 요청 받은 사람에게 친구 추가 알림 (요청 보낸 사람 정보)
        Map<String, Object> receiverEvent = Map.of(
                "type", "FRIEND_ADDED",
                "userId", receiver.getId(),
                "friendId", sender.getId(),
                "friendDisplayName", sender.getDisplayName(),
                "friendEmail", sender.getEmail(),
                "friendStatus", sender.getStatus().name()
        );
        messagingTemplate.convertAndSend("/sub/friends/" + receiver.getId(), receiverEvent);

        // 기존 알림 서비스 호출
        notificationService.create(NotificationCreateCommand.builder()
                .userId(friendRequest.getRequestSenderId())
                .type(NotificationType.FRIEND_REQ)
                .title("친구 요청 수락")
                .body(acceptorDisplayName + "님이 친구 요청을 수락했습니다")
                .build());
    }

    /** 두 사용자 간 친구 관계 존재 여부 확인 (ID 정렬 후 조회) */
    private boolean existsFriendship(Long userId1, Long userId2) {
        Long smallId = Math.min(userId1, userId2);
        Long largeId = Math.max(userId1, userId2);
        return friendshipRepository.existsByOrderedIds(smallId, largeId);
    }

    /** 친구 요청 리스트를 응답 DTO 리스트로 변환 (관련 User를 한 번에 조회하여 N+1 방지) */
    private List<FriendRequestResponse> toFriendRequestResponses(List<FriendRequest> requests) {
        if (requests.isEmpty()) {
            return List.of();
        }

        // 관련 사용자 ID 수집
        List<Long> userIds = new ArrayList<>();
        for (FriendRequest req : requests) {
            userIds.add(req.getRequestSenderId());
            userIds.add(req.getRequestReceiverId());
        }

        Map<Long, User> userMap = userRepository.findByIdIn(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        return requests.stream()
                .map(req -> FriendRequestResponse.from(
                        req,
                        userMap.get(req.getRequestSenderId()),
                        userMap.get(req.getRequestReceiverId())))
                .collect(Collectors.toList());
    }
}
