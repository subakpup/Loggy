package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.response.DmMessageResponse;
import com.c208.loggy.dto.response.DmSessionResponse;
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

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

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

    // DM 세션 생성: 신규 세션 및 멤버 저장
    @Test
    void createOrGetSession_NewSession_Success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(mockUser(1L)));
        when(dmSessionRepository.findByUser1IdAndUser2Id(1L, 2L)).thenReturn(Optional.empty());
        when(dmSessionRepository.save(any(DmSession.class))).thenAnswer(invocation -> {
            DmSession session = invocation.getArgument(0);
            setField(session, "id", 10L);
            return session;
        });

        DmSession session = dmService.createOrGetSession(2L, 1L);

        assertThat(session.getId()).isEqualTo(10L);
        assertThat(session.getUser1Id()).isEqualTo(1L);
        assertThat(session.getUser2Id()).isEqualTo(2L);
        verify(dmSessionMemberRepository, times(2)).save(any(DmSessionMember.class));
    }

    // DM 세션 생성: 기존 세션 반환
    @Test
    void createOrGetSession_ExistingSession_ReturnsExisting() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(mockUser(2L)));
        DmSession existing = DmSession.builder()
                .id(5L)
                .user1Id(1L)
                .user2Id(2L)
                .createdAt(LocalDateTime.now())
                .lastMessageAt(LocalDateTime.now())
                .build();
        when(dmSessionRepository.findByUser1IdAndUser2Id(1L, 2L)).thenReturn(Optional.of(existing));

        DmSession session = dmService.createOrGetSession(1L, 2L);

        assertThat(session.getId()).isEqualTo(5L);
        verify(dmSessionRepository, times(0)).save(any(DmSession.class));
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
        when(dmSessionMemberRepository.findByUserId(1L)).thenReturn(List.of(
                DmSessionMember.builder().sessionId(1L).userId(1L).build()
        ));
        when(dmSessionRepository.findAllById(List.of(1L))).thenReturn(List.of(session));
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> dmService.getSessionList(1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.USER_NOT_FOUND);
    }

    // DM 세션 목록: 세션 멤버 정보가 없으면 unreadCount=0
    @Test
    void getSessionList_SessionMemberNotFound_ReturnsZeroUnread() {
        DmSession session = DmSession.builder()
                .id(1L)
                .user1Id(1L)
                .user2Id(2L)
                .createdAt(LocalDateTime.now())
                .lastMessageAt(LocalDateTime.now())
                .build();
        when(dmSessionMemberRepository.findByUserId(1L)).thenReturn(List.of(
                DmSessionMember.builder().sessionId(1L).userId(1L).build()
        ));
        when(dmSessionRepository.findAllById(List.of(1L))).thenReturn(List.of(session));
        when(userRepository.findById(2L)).thenReturn(Optional.of(mockUser(2L)));
        when(directMessageRepository.findTopBySessionIdOrderBySeqDesc(1L))
                .thenReturn(Optional.empty());
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 1L))
                .thenReturn(Optional.empty());

        List<DmSessionResponse> responses = dmService.getSessionList(1L);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getUnreadCount()).isEqualTo(0L);
    }

    // DM 세션 목록 조회: 마지막 메시지/미읽음 수 포함
    @Test
    void getSessionList_Success() {
        DmSession session = DmSession.builder()
                .id(1L)
                .user1Id(1L)
                .user2Id(2L)
                .createdAt(LocalDateTime.now())
                .lastMessageAt(LocalDateTime.now())
                .build();
        when(dmSessionMemberRepository.findByUserId(1L)).thenReturn(List.of(
                DmSessionMember.builder().sessionId(1L).userId(1L).build()
        ));
        when(dmSessionRepository.findAllById(List.of(1L))).thenReturn(List.of(session));
        when(userRepository.findById(2L)).thenReturn(Optional.of(mockUser(2L)));
        DirectMessage lastMessage = DirectMessage.builder()
                .id(50L)
                .sessionId(1L)
                .senderId(2L)
                .content("last")
                .seq(10)
                .sendAt(LocalDateTime.now())
                .build();
        when(directMessageRepository.findTopBySessionIdOrderBySeqDesc(1L))
                .thenReturn(Optional.of(lastMessage));
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(DmSessionMember.builder().sessionId(1L).userId(1L).lastReadDmId(10L).build()));
        when(directMessageRepository.countBySessionIdAndIdGreaterThan(1L, 10L)).thenReturn(3L);

        List<DmSessionResponse> responses = dmService.getSessionList(1L);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getSessionId()).isEqualTo(1L);
        assertThat(responses.get(0).getOtherUserId()).isEqualTo(2L);
        assertThat(responses.get(0).getLastMessage()).isEqualTo("last");
        assertThat(responses.get(0).getUnreadCount()).isEqualTo(3L);
    }

    // DM 메시지 조회: 세션 접근 권한이 없으면 DM_SESSION_ACCESS_DENIED
    @Test
    void getMessages_AccessDenied_ThrowsException() {
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> dmService.getMessages(1L, 0, null, 20, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.DM_SESSION_ACCESS_DENIED);
    }

    // DM 메시지 조회: 세션이 없으면 DM_SESSION_NOT_FOUND
    @Test
    void getMessages_SessionNotFound_ThrowsException() {
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(DmSessionMember.builder().sessionId(1L).userId(1L).build()));
        when(dmSessionRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> dmService.getMessages(1L, 0, null, 20, 1L))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.DM_SESSION_NOT_FOUND);
    }

    // DM 메시지 조회: 읽음 여부 포함 목록 반환
    @Test
    void getMessages_Success() {
        DmSession session = DmSession.builder()
                .id(1L)
                .user1Id(1L)
                .user2Id(2L)
                .createdAt(LocalDateTime.now())
                .lastMessageAt(LocalDateTime.now())
                .build();
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(DmSessionMember.builder().sessionId(1L).userId(1L).build()));
        when(dmSessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 2L))
                .thenReturn(Optional.of(DmSessionMember.builder().sessionId(1L).userId(2L).lastReadDmId(1L).build()));
        DirectMessage msg1 = DirectMessage.builder()
                .id(1L)
                .sessionId(1L)
                .senderId(2L)
                .content("m1")
                .seq(1)
                .sendAt(LocalDateTime.now())
                .build();
        DirectMessage msg2 = DirectMessage.builder()
                .id(2L)
                .sessionId(1L)
                .senderId(1L)
                .content("m2")
                .seq(2)
                .sendAt(LocalDateTime.now())
                .build();
        when(directMessageRepository.findBySessionIdOrderBySeqDesc(eq(1L), any()))
                .thenReturn(new java.util.ArrayList<>(List.of(msg2, msg1)));

        List<DmMessageResponse> responses = dmService.getMessages(1L, 0, null, 20, 1L);

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getIsRead()).isTrue();
        assertThat(responses.get(1).getIsRead()).isFalse();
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

    // DM 메시지 전송: 저장 및 WS 전송
    @Test
    void sendMessage_Success() {
        DmSession session = DmSession.builder()
                .id(1L)
                .user1Id(1L)
                .user2Id(2L)
                .createdAt(LocalDateTime.now())
                .lastMessageAt(LocalDateTime.now())
                .build();
        when(dmSessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(DmSessionMember.builder().sessionId(1L).userId(1L).build()));
        DirectMessage last = DirectMessage.builder()
                .id(4L)
                .sessionId(1L)
                .senderId(2L)
                .content("prev")
                .seq(4)
                .sendAt(LocalDateTime.now())
                .build();
        when(directMessageRepository.findTopBySessionIdOrderBySeqDesc(1L))
                .thenReturn(Optional.of(last));
        DirectMessage saved = DirectMessage.builder()
                .id(5L)
                .sessionId(1L)
                .senderId(1L)
                .content("hi")
                .seq(5)
                .sendAt(LocalDateTime.now())
                .build();
        when(directMessageRepository.save(any(DirectMessage.class))).thenReturn(saved);

        DmMessageResponse response = dmService.sendMessage(1L, 1L, "hi");

        assertThat(response.getId()).isEqualTo(5L);
        assertThat(response.getSeq()).isEqualTo(5);
        verify(messagingTemplate).convertAndSend(eq("/sub/dm/2"), any(DmMessageResponse.class));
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

    // DM 읽음 처리: lastReadDmId 업데이트
    @Test
    void markAsRead_Success() {
        DirectMessage lastMessage = DirectMessage.builder()
                .id(9L)
                .sessionId(1L)
                .senderId(2L)
                .content("msg")
                .seq(9)
                .sendAt(LocalDateTime.now())
                .build();
        DmSessionMember member = DmSessionMember.builder().sessionId(1L).userId(1L).build();
        when(dmSessionMemberRepository.findBySessionIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(member));
        when(directMessageRepository.findTopBySessionIdOrderBySeqDesc(1L))
                .thenReturn(Optional.of(lastMessage));

        dmService.markAsRead(1L, 1L);

        assertThat(member.getLastReadDmId()).isEqualTo(9L);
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
