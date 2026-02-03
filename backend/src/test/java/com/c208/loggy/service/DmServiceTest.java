package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.dm.DirectMessage;
import com.c208.loggy.entity.dm.DmSession;
import com.c208.loggy.entity.dm.DmSessionMember;
import com.c208.loggy.repository.DirectMessageRepository;
import com.c208.loggy.repository.DmSessionMemberRepository;
import com.c208.loggy.repository.DmSessionRepository;
import com.c208.loggy.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DmServiceTest {

    @InjectMocks
    private DmService dmService;

    @Mock
    private DmSessionRepository dmSessionRepository;
    @Mock
    private DmSessionMemberRepository dmSessionMemberRepository;
    @Mock
    private DirectMessageRepository directMessageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SimpMessagingTemplate messagingTemplate;

    // DM 세션 생성: 자기 자신에게 보내면 DM_SELF_MESSAGE
    @Test
    void createOrGetSession_ToSelf_ThrowsException() {
        assertThatThrownBy(() -> dmService.createOrGetSession(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.DM_SELF_MESSAGE);
    }

    // DM 세션 생성: 대상 유저가 없으면 USER_NOT_FOUND
    @Test
    void createOrGetSession_TargetNotFound_ThrowsException() {
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> dmService.createOrGetSession(1L, 2L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // DM 세션 목록: 상대 유저가 없으면 USER_NOT_FOUND
    @Test
    void getSessionList_UserNotFound_ThrowsException() {
        DmSession session = DmSession.builder()
                .id(1L)
                .user1Id(1L)
                .user2Id(2L)
                .createdAt(LocalDateTime.now())
                .lastMessageAt(LocalDateTime.now())
                .build();
        when(dmSessionRepository.findByUser1IdOrUser2IdOrderByLastMessageAtDesc(1L, 1L))
                .thenReturn(List.of(session));
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> dmService.getSessionList(1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // DM 세션 목록: 세션 멤버 정보가 없으면 DM_SESSION_NOT_FOUND
    @Test
    void getSessionList_SessionMemberNotFound_ThrowsException() {
        DmSession session = DmSession.builder()
                .id(1L)
                .user1Id(1L)
                .user2Id(2L)
                .createdAt(LocalDateTime.now())
                .lastMessageAt(LocalDateTime.now())
                .build();
        when(dmSessionRepository.findByUser1IdOrUser2IdOrderByLastMessageAtDesc(1L, 1L))
                .thenReturn(List.of(session));
        when(userRepository.findById(2L)).thenReturn(Optional.of(mockUser(2L)));
        when(directMessageRepository.findTopBySessionIdOrderBySeqDesc(1L))
                .thenReturn(Optional.empty());
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> dmService.getSessionList(1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.DM_SESSION_NOT_FOUND);
    }

    // DM 메시지 조회: 세션 접근 권한이 없으면 DM_SESSION_ACCESS_DENIED
    @Test
    void getMessages_AccessDenied_ThrowsException() {
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> dmService.getMessages(1L, 0, 20, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.DM_SESSION_ACCESS_DENIED);
    }

    // DM 메시지 조회: 세션이 없으면 DM_SESSION_NOT_FOUND
    @Test
    void getMessages_SessionNotFound_ThrowsException() {
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(DmSessionMember.builder().sessionId(1L).userId(1L).build()));
        when(dmSessionRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> dmService.getMessages(1L, 0, 20, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.DM_SESSION_NOT_FOUND);
    }

    // DM 메시지 전송: 세션이 없으면 DM_SESSION_NOT_FOUND
    @Test
    void sendMessage_SessionNotFound_ThrowsException() {
        when(dmSessionRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> dmService.sendMessage(1L, 1L, "hi"))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.DM_SESSION_NOT_FOUND);
    }

    // DM 메시지 전송: 접근 권한이 없으면 DM_SESSION_ACCESS_DENIED
    @Test
    void sendMessage_AccessDenied_ThrowsException() {
        DmSession session = DmSession.builder()
                .id(1L)
                .user1Id(1L)
                .user2Id(2L)
                .createdAt(LocalDateTime.now())
                .lastMessageAt(LocalDateTime.now())
                .build();
        when(dmSessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> dmService.sendMessage(1L, 1L, "hi"))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.DM_SESSION_ACCESS_DENIED);
    }

    // DM 읽음 처리: 접근 권한이 없으면 DM_SESSION_ACCESS_DENIED
    @Test
    void markAsRead_AccessDenied_ThrowsException() {
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> dmService.markAsRead(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.DM_SESSION_ACCESS_DENIED);
    }

    // DM 읽음 처리: 세션 멤버가 없으면 DM_SESSION_NOT_FOUND
    @Test
    void markAsRead_SessionMemberNotFound_ThrowsException() {
        DirectMessage lastMessage = DirectMessage.builder()
                .id(1L)
                .sessionId(1L)
                .senderId(1L)
                .content("msg")
                .seq(1)
                .sendAt(LocalDateTime.now())
                .build();
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(DmSessionMember.builder().sessionId(1L).userId(1L).build()),
                        Optional.empty());
        when(directMessageRepository.findTopBySessionIdOrderBySeqDesc(1L))
                .thenReturn(Optional.of(lastMessage));

        assertThatThrownBy(() -> dmService.markAsRead(1L, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.DM_SESSION_NOT_FOUND);
    }

    private User mockUser(Long id) {
        return User.builder()
                .email("user" + id + "@example.com")
                .passwordHash("hash")
                .displayName("user" + id)
                .build();
    }
}
