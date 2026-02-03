package com.c208.loggy.controller;

import com.c208.loggy.dto.redis.ChatMessageDto;
import com.c208.loggy.service.ChatService;
import com.c208.loggy.type.ChatScopeType;
import com.c208.loggy.type.ChatType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatWebSocketControllerTest {

    @Mock
    private ChatService chatService;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private ChatWebSocketController controller;

    @Test
    void handleMessage_success_broadcasts() {
        ChatMessageDto input = ChatMessageDto.builder()
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(3L)
                .content("hello")
                .chatType(ChatType.INFO)
                .build();

        ChatMessageDto saved = ChatMessageDto.builder()
                .scopeType(ChatScopeType.ISSUE)
                .scopeId(1L)
                .userId(3L)
                .content("hello")
                .chatType(ChatType.INFO)
                .build();

        when(chatService.sendMessage(any(ChatMessageDto.class))).thenReturn(saved);

        controller.handleMessage(input, null);

        verify(messagingTemplate).convertAndSend("/sub/chats/issue/1", saved);
    }
}
