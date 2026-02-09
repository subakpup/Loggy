package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.FriendRequestCreateDto;
import com.c208.loggy.dto.request.FriendRequestRespondDto;
import com.c208.loggy.dto.request.NotificationCreateCommand;
import com.c208.loggy.dto.response.FriendListResponse;
import com.c208.loggy.dto.response.FriendRequestResponse;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.friend.FriendRequest;
import com.c208.loggy.entity.friend.Friendship;
import com.c208.loggy.repository.FriendRequestRepository;
import com.c208.loggy.repository.FriendshipRepository;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.FriendRequestStatus;
import com.c208.loggy.type.NotificationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FriendServiceImplTest {

    @InjectMocks
    private FriendServiceImpl friendService;

    @Mock
    private FriendRequestRepository friendRequestRepository;
    @Mock
    private FriendshipRepository friendshipRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private SimpMessagingTemplate messagingTemplate;

    // 친구 요청: 자기 자신이면 FRIEND_REQUEST_TO_SELF
    @Test
    void sendRequest_ToSelf_ThrowsException() {
        FriendRequestCreateDto request = mock(FriendRequestCreateDto.class);
        when(request.getTargetUserId()).thenReturn(1L);

        assertThatThrownBy(() -> friendService.sendRequest(1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.FRIEND_REQUEST_TO_SELF);
    }

    // 친구 요청: 대상 유저가 없으면 USER_NOT_FOUND
    @Test
    void sendRequest_TargetNotFound_ThrowsException() {
        FriendRequestCreateDto request = mock(FriendRequestCreateDto.class);
        when(request.getTargetUserId()).thenReturn(2L);
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> friendService.sendRequest(1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // 친구 요청: 이미 친구면 FRIEND_ALREADY_EXISTS
    @Test
    void sendRequest_AlreadyFriend_ThrowsException() {
        FriendRequestCreateDto request = mock(FriendRequestCreateDto.class);
        when(request.getTargetUserId()).thenReturn(2L);
        when(userRepository.findById(2L)).thenReturn(Optional.of(mockUser(2L)));
        when(friendshipRepository.existsByOrderedIds(1L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> friendService.sendRequest(1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.FRIEND_ALREADY_EXISTS);
    }

    // 친구 요청: 이미 보낸 요청이면 FRIEND_REQUEST_ALREADY_EXISTS
    @Test
    void sendRequest_RequestAlreadyExists_ThrowsException() {
        FriendRequestCreateDto request = mock(FriendRequestCreateDto.class);
        when(request.getTargetUserId()).thenReturn(2L);
        when(userRepository.findById(2L)).thenReturn(Optional.of(mockUser(2L)));
        when(friendshipRepository.existsByOrderedIds(1L, 2L)).thenReturn(false);
        when(friendRequestRepository.existsByRequestSenderIdAndRequestReceiverIdAndStatus(
                1L, 2L, FriendRequestStatus.PENDING)).thenReturn(true);

        assertThatThrownBy(() -> friendService.sendRequest(1L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.FRIEND_REQUEST_ALREADY_EXISTS);
    }

    // 친구 요청: 정상 요청 저장 및 알림 호출
    @Test
    void sendRequest_Success_CreatesRequestAndNotification() {
        FriendRequestCreateDto request = mock(FriendRequestCreateDto.class);
        when(request.getTargetUserId()).thenReturn(2L);
        User sender = mockUser(1L);
        User target = mockUser(2L);
        setField(sender, "id", 1L);
        setField(target, "id", 2L);
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(friendshipRepository.existsByOrderedIds(1L, 2L)).thenReturn(false);
        when(friendRequestRepository.existsByRequestSenderIdAndRequestReceiverIdAndStatus(
                1L, 2L, FriendRequestStatus.PENDING)).thenReturn(false);
        when(friendRequestRepository.findByRequestSenderIdAndRequestReceiverIdAndStatus(
                2L, 1L, FriendRequestStatus.PENDING)).thenReturn(Optional.empty());
        when(userRepository.findById(1L)).thenReturn(Optional.of(sender));
        doAnswer(invocation -> {
            FriendRequest saved = invocation.getArgument(0);
            setField(saved, "id", 10L);
            return saved;
        }).when(friendRequestRepository).save(any(FriendRequest.class));

        FriendRequestResponse response = friendService.sendRequest(1L, request);

        assertThat(response.getSenderId()).isEqualTo(1L);
        assertThat(response.getReceiverId()).isEqualTo(2L);
        assertThat(response.getStatus()).isEqualTo(FriendRequestStatus.PENDING.name());
        verify(notificationService).create(any(NotificationCreateCommand.class));
    }

    // 친구 요청: 역방향 PENDING 존재 시 자동 수락
    @Test
    void sendRequest_ReversePending_AcceptsAndCreatesFriendship() {
        FriendRequestCreateDto request = mock(FriendRequestCreateDto.class);
        when(request.getTargetUserId()).thenReturn(2L);
        User sender = mockUser(1L);
        User target = mockUser(2L);
        setField(sender, "id", 1L);
        setField(target, "id", 2L);
        FriendRequest reverse = FriendRequest.builder()
                .requestSenderId(2L)
                .requestReceiverId(1L)
                .build();
        setField(reverse, "id", 11L);
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(friendshipRepository.existsByOrderedIds(1L, 2L)).thenReturn(false);
        when(friendRequestRepository.existsByRequestSenderIdAndRequestReceiverIdAndStatus(
                1L, 2L, FriendRequestStatus.PENDING)).thenReturn(false);
        when(friendRequestRepository.findByRequestSenderIdAndRequestReceiverIdAndStatus(
                2L, 1L, FriendRequestStatus.PENDING)).thenReturn(Optional.of(reverse));
        when(userRepository.findById(1L)).thenReturn(Optional.of(sender));

        FriendRequestResponse response = friendService.sendRequest(1L, request);

        assertThat(response.getStatus()).isEqualTo(FriendRequestStatus.ACCEPTED.name());
        verify(friendshipRepository).save(any(Friendship.class));
        verify(notificationService).create(any(NotificationCreateCommand.class));
    }

    // 친구 요청 응답: 요청이 없으면 FRIEND_REQUEST_NOT_FOUND
    @Test
    void respondRequest_NotFound_ThrowsException() {
        FriendRequestRespondDto request = mock(FriendRequestRespondDto.class);
        when(friendRequestRepository.findByRequestSenderIdAndRequestReceiverIdAndStatus(
                2L, 1L, FriendRequestStatus.PENDING)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> friendService.respondRequest(1L, 2L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.FRIEND_REQUEST_NOT_FOUND);
    }

    // 친구 요청 응답: 수신자가 아니면 FRIEND_REQUEST_NOT_RECEIVER
    @Test
    void respondRequest_NotReceiver_ThrowsException() {
        FriendRequestRespondDto request = mock(FriendRequestRespondDto.class);
        FriendRequest friendRequest = FriendRequest.builder()
                .requestSenderId(2L)
                .requestReceiverId(3L)
                .build();
        when(friendRequestRepository.findByRequestSenderIdAndRequestReceiverIdAndStatus(
                2L, 1L, FriendRequestStatus.PENDING)).thenReturn(Optional.of(friendRequest));

        assertThatThrownBy(() -> friendService.respondRequest(1L, 2L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.FRIEND_REQUEST_NOT_RECEIVER);
    }

    // 친구 요청 응답: 수신자 사용자 미존재면 USER_NOT_FOUND
    @Test
    void respondRequest_UserNotFound_ThrowsException() {
        FriendRequestRespondDto request = mock(FriendRequestRespondDto.class);
        when(request.getAccept()).thenReturn(true);
        FriendRequest friendRequest = FriendRequest.builder()
                .requestSenderId(2L)
                .requestReceiverId(1L)
                .build();
        when(friendRequestRepository.findByRequestSenderIdAndRequestReceiverIdAndStatus(
                2L, 1L, FriendRequestStatus.PENDING)).thenReturn(Optional.of(friendRequest));
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> friendService.respondRequest(1L, 2L, request))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // 친구 요청 응답: 수락 처리
    @Test
    void respondRequest_Accept_Success() {
        FriendRequestRespondDto request = mock(FriendRequestRespondDto.class);
        when(request.getAccept()).thenReturn(true);
        FriendRequest friendRequest = FriendRequest.builder()
                .requestSenderId(2L)
                .requestReceiverId(1L)
                .build();
        when(friendRequestRepository.findByRequestSenderIdAndRequestReceiverIdAndStatus(
                2L, 1L, FriendRequestStatus.PENDING)).thenReturn(Optional.of(friendRequest));
        User receiver = mockUser(1L);
        setField(receiver, "id", 1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(receiver));
        User sender = mockUser(2L);
        setField(sender, "id", 2L);
        when(userRepository.findById(2L)).thenReturn(Optional.of(sender));

        friendService.respondRequest(1L, 2L, request);

        assertThat(friendRequest.getStatus()).isEqualTo(FriendRequestStatus.ACCEPTED);
        verify(friendshipRepository).save(any(Friendship.class));
        verify(notificationService).create(any(NotificationCreateCommand.class));
    }

    // 친구 요청 응답: 거절 처리
    @Test
    void respondRequest_Reject_Success() {
        FriendRequestRespondDto request = mock(FriendRequestRespondDto.class);
        when(request.getAccept()).thenReturn(false);
        FriendRequest friendRequest = FriendRequest.builder()
                .requestSenderId(2L)
                .requestReceiverId(1L)
                .build();
        when(friendRequestRepository.findByRequestSenderIdAndRequestReceiverIdAndStatus(
                2L, 1L, FriendRequestStatus.PENDING)).thenReturn(Optional.of(friendRequest));

        friendService.respondRequest(1L, 2L, request);

        assertThat(friendRequest.getStatus()).isEqualTo(FriendRequestStatus.REJECTED);
    }

    // 친구 요청 취소: 요청이 없으면 FRIEND_REQUEST_NOT_FOUND
    @Test
    void cancelRequest_NotFound_ThrowsException() {
        when(friendRequestRepository.findByRequestSenderIdAndRequestReceiverIdAndStatus(
                1L, 2L, FriendRequestStatus.PENDING)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> friendService.cancelRequest(1L, 2L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.FRIEND_REQUEST_NOT_FOUND);
    }

    // 친구 요청 취소: 발신자가 아니면 FRIEND_REQUEST_NOT_SENDER
    @Test
    void cancelRequest_NotSender_ThrowsException() {
        FriendRequest friendRequest = FriendRequest.builder()
                .requestSenderId(2L)
                .requestReceiverId(1L)
                .build();
        when(friendRequestRepository.findByRequestSenderIdAndRequestReceiverIdAndStatus(
                1L, 2L, FriendRequestStatus.PENDING)).thenReturn(Optional.of(friendRequest));

        assertThatThrownBy(() -> friendService.cancelRequest(1L, 2L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.FRIEND_REQUEST_NOT_SENDER);
    }

    // 친구 요청 취소: 상태 CANCELED 반영
    @Test
    void cancelRequest_Success() {
        FriendRequest friendRequest = FriendRequest.builder()
                .requestSenderId(1L)
                .requestReceiverId(2L)
                .build();
        setField(friendRequest, "id", 15L);
        when(friendRequestRepository.findByRequestSenderIdAndRequestReceiverIdAndStatus(
                1L, 2L, FriendRequestStatus.PENDING)).thenReturn(Optional.of(friendRequest));

        friendService.cancelRequest(1L, 2L);

        assertThat(friendRequest.getStatus()).isEqualTo(FriendRequestStatus.CANCELED);
        verify(notificationService).deleteByUserIdAndTypeAndRefDetailId(
                eq(2L), eq(NotificationType.FRIEND_REQ), eq(15L));
    }

    // 받은 요청 조회: 응답 리스트 반환
    @Test
    void getReceivedRequests_ReturnsResponses() {
        FriendRequest friendRequest = FriendRequest.builder()
                .requestSenderId(2L)
                .requestReceiverId(1L)
                .build();
        setField(friendRequest, "id", 20L);
        when(friendRequestRepository.findByRequestReceiverIdAndStatus(1L, FriendRequestStatus.PENDING))
                .thenReturn(List.of(friendRequest));
        User sender = mockUser(2L);
        User receiver = mockUser(1L);
        setField(sender, "id", 2L);
        setField(receiver, "id", 1L);
        when(userRepository.findByIdIn(any())).thenReturn(List.of(sender, receiver));

        List<FriendRequestResponse> responses = friendService.getReceivedRequests(1L);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getSenderId()).isEqualTo(2L);
        assertThat(responses.get(0).getReceiverId()).isEqualTo(1L);
    }

    // 보낸 요청 조회: 응답 리스트 반환
    @Test
    void getSentRequests_ReturnsResponses() {
        FriendRequest friendRequest = FriendRequest.builder()
                .requestSenderId(1L)
                .requestReceiverId(2L)
                .build();
        setField(friendRequest, "id", 21L);
        when(friendRequestRepository.findByRequestSenderIdAndStatus(1L, FriendRequestStatus.PENDING))
                .thenReturn(List.of(friendRequest));
        User sender = mockUser(1L);
        User receiver = mockUser(2L);
        setField(sender, "id", 1L);
        setField(receiver, "id", 2L);
        when(userRepository.findByIdIn(any())).thenReturn(List.of(sender, receiver));

        List<FriendRequestResponse> responses = friendService.getSentRequests(1L);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getSenderId()).isEqualTo(1L);
        assertThat(responses.get(0).getReceiverId()).isEqualTo(2L);
    }

    // 친구 목록 조회: 리스트 반환
    @Test
    void getFriends_ReturnsFriendList() {
        Friendship friendship = Friendship.builder()
                .userId(1L)
                .friendId(2L)
                .build();
        when(friendshipRepository.findAllByUserId(1L)).thenReturn(List.of(friendship));
        User friend = mockUser(2L);
        setField(friend, "id", 2L);
        when(userRepository.findByIdIn(any())).thenReturn(List.of(friend));

        List<FriendListResponse> responses = friendService.getFriends(1L);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getUserId()).isEqualTo(2L);
    }

    // 친구 삭제: 친구 관계가 없으면 FRIEND_NOT_FOUND
    @Test
    void deleteFriend_NotFound_ThrowsException() {
        when(friendshipRepository.existsByOrderedIds(1L, 2L)).thenReturn(false);

        assertThatThrownBy(() -> friendService.deleteFriend(1L, 2L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.FRIEND_NOT_FOUND);
    }

    // 친구 삭제: 관계 삭제 처리
    @Test
    void deleteFriend_Success() {
        when(friendshipRepository.existsByOrderedIds(1L, 2L)).thenReturn(true);

        friendService.deleteFriend(2L, 1L);

        verify(friendshipRepository).deleteByUserIdAndFriendId(1L, 2L);
    }

    private User mockUser(Long id) {
        return User.builder()
                .email("user" + id + "@example.com")
                .passwordHash("hash")
                .displayName("user" + id)
                .build();
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new IllegalStateException("Failed to set field: " + fieldName, e);
        }
    }
}
