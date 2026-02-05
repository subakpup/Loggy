package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.redis.ChatMessageDto;
import com.c208.loggy.entity.Chat;
import com.c208.loggy.repository.ChatRepository;
import com.c208.loggy.type.ChatScopeType;
import com.c208.loggy.type.ChatType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @InjectMocks
    private ChatService chatService;

    @Mock
    private ChatRedisService chatRedisService;
    @Mock
    private ChatRepository chatRepository;

    // 채팅 전송: MEETING 스코프 + 커밋 타입이면 INVALID_CHAT_SCOPE
    @Test
    void sendMessage_InvalidScope_ThrowsException() {
        ChatMessageDto message = ChatMessageDto.builder()
                .scopeType(ChatScopeType.MEETING)
                .scopeId(1L)
                .userId(1L)
                .content("msg")
                .chatType(ChatType.INFO)
                .build();

        assertThatThrownBy(() -> chatService.sendMessage(message))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_CHAT_SCOPE);
    }

    // 채팅 전송: ANSWER인데 refChatId 없으면 ANSWER_REQUIRES_REF
    @Test
    void sendMessage_AnswerRequiresRef_ThrowsException() {
        ChatMessageDto message = ChatMessageDto.builder()
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(1L)
                .content("msg")
                .chatType(ChatType.ANSWER)
                .refChatId(null)
                .build();

        assertThatThrownBy(() -> chatService.sendMessage(message))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ANSWER_REQUIRES_REF);
    }

    // 채팅 전송: refChatId가 있는데 ANSWER가 아니면 INVALID_REF_CHAT
    @Test
    void sendMessage_InvalidRefChat_ThrowsException() {
        ChatMessageDto message = ChatMessageDto.builder()
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(1L)
                .content("msg")
                .chatType(ChatType.INFO)
                .refChatId(10L)
                .build();

        assertThatThrownBy(() -> chatService.sendMessage(message))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_REF_CHAT);
    }

    // 채팅 전송: 참조 채팅이 없으면 REF_CHAT_NOT_FOUND
    @Test
    void sendMessage_RefChatNotFound_ThrowsException() {
        ChatMessageDto message = ChatMessageDto.builder()
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(1L)
                .content("msg")
                .chatType(ChatType.ANSWER)
                .refChatId(10L)
                .build();
        when(chatRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> chatService.sendMessage(message))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.REF_CHAT_NOT_FOUND);
    }

    // 채팅 전송: ANSWER 대상이 QUESTION이 아니면 INVALID_ANSWER_TARGET
    @Test
    void sendMessage_InvalidAnswerTarget_ThrowsException() {
        ChatMessageDto message = ChatMessageDto.builder()
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(1L)
                .content("msg")
                .chatType(ChatType.ANSWER)
                .refChatId(10L)
                .build();
        Chat refChat = Chat.builder()
                .id(10L)
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(2L)
                .chatType(ChatType.INFO)
                .content("ref")
                .seq(1L)
                .sendAt(java.time.LocalDateTime.now())
                .build();
        when(chatRepository.findById(10L)).thenReturn(Optional.of(refChat));

        assertThatThrownBy(() -> chatService.sendMessage(message))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_ANSWER_TARGET);
    }

    // 채팅 전송: 다른 스코프 참조면 CROSS_SCOPE_REF_NOT_ALLOWED
    @Test
    void sendMessage_CrossScopeRef_ThrowsException() {
        ChatMessageDto message = ChatMessageDto.builder()
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(1L)
                .content("msg")
                .chatType(ChatType.ANSWER)
                .refChatId(10L)
                .build();
        Chat refChat = Chat.builder()
                .id(10L)
                .scopeType(ChatScopeType.BRANCH)
                .scopeId(2L)
                .userId(2L)
                .chatType(ChatType.QUESTION)
                .content("ref")
                .seq(1L)
                .sendAt(java.time.LocalDateTime.now())
                .build();
        when(chatRepository.findById(10L)).thenReturn(Optional.of(refChat));

        assertThatThrownBy(() -> chatService.sendMessage(message))
                .isInstanceOf(CustomException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.CROSS_SCOPE_REF_NOT_ALLOWED);
    }

    // 채팅 전송: chatType 없으면 Redis 저장
    @Test
    void sendMessage_SaveToRedis_Success() {
        ChatMessageDto message = ChatMessageDto.builder()
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(1L)
                .content("msg")
                .chatType(null)
                .build();
        when(chatRedisService.getNextSeq(ChatScopeType.ISSUE, 1L)).thenReturn(5L);
        when(chatRedisService.saveMessageWithSeq(any(ChatMessageDto.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ChatMessageDto response = chatService.sendMessage(message);

        assertThat(response.getSeq()).isEqualTo(5L);
        assertThat(response.getContent()).isEqualTo("msg");
        verify(chatRedisService).saveMessageWithSeq(any(ChatMessageDto.class));
    }

    // 채팅 전송: chatType 있으면 DB 저장
    @Test
    void sendMessage_SaveToDatabase_Success() {
        ChatMessageDto message = ChatMessageDto.builder()
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(1L)
                .content("msg")
                .chatType(ChatType.INFO)
                .build();
        when(chatRedisService.getNextSeq(ChatScopeType.ISSUE, 1L)).thenReturn(3L);
        when(chatRepository.save(any(Chat.class))).thenAnswer(invocation -> {
            Chat chat = invocation.getArgument(0);
            setField(chat, "id", 10L);
            return chat;
        });

        ChatMessageDto response = chatService.sendMessage(message);

        assertThat(response.getSeq()).isEqualTo(3L);
        assertThat(response.getChatType()).isEqualTo(ChatType.INFO);
        assertThat(response.getContent()).isEqualTo("msg");
        verify(chatRepository).save(any(Chat.class));
    }

    // 채팅 이력 조회: Redis + DB 병합 정렬
    @Test
    void getChatHistory_MergeRedisAndDb_ReturnsSorted() {
        ChatMessageDto redis1 = ChatMessageDto.builder()
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(2L)
                .content("r1")
                .seq(1L)
                .build();
        ChatMessageDto redis3 = ChatMessageDto.builder()
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(2L)
                .content("r3")
                .seq(3L)
                .build();
        when(chatRedisService.getAllMessages(ChatScopeType.ISSUE, 1L))
                .thenReturn(List.of(redis1, redis3));

        Chat db2 = Chat.builder()
                .id(10L)
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(1L)
                .chatType(ChatType.INFO)
                .content("d2")
                .seq(2L)
                .sendAt(LocalDateTime.now())
                .build();
        when(chatRepository.findByScopeTypeAndScopeIdOrderBySeqDesc(any(), any(), any()))
                .thenReturn(List.of(db2));

        List<ChatMessageDto> result = chatService.getChatHistory(
                ChatScopeType.ISSUE, 1L, 0L, null, 50);

        assertThat(result).extracting(ChatMessageDto::getSeq).containsExactly(1L, 2L, 3L);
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
