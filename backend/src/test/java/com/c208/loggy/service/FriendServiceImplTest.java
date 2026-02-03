package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.FriendRequestCreateDto;
import com.c208.loggy.dto.request.FriendRequestRespondDto;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.friend.FriendRequest;
import com.c208.loggy.repository.FriendRequestRepository;
import com.c208.loggy.repository.FriendshipRepository;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.FriendRequestStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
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

    // 친구 삭제: 친구 관계가 없으면 FRIEND_NOT_FOUND
    @Test
    void deleteFriend_NotFound_ThrowsException() {
        when(friendshipRepository.existsByOrderedIds(1L, 2L)).thenReturn(false);

        assertThatThrownBy(() -> friendService.deleteFriend(1L, 2L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.FRIEND_NOT_FOUND);
    }

    private User mockUser(Long id) {
        return User.builder()
                .email("user" + id + "@example.com")
                .passwordHash("hash")
                .displayName("user" + id)
                .build();
    }
}
