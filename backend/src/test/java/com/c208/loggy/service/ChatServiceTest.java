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

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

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
}
