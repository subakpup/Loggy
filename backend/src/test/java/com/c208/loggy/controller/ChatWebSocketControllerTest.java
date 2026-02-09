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

import java.security.Principal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Chat WebSocket handler tests: broadcast saved message to subscribers.
@ExtendWith(MockitoExtension.class)
class ChatWebSocketControllerTest {

    @Mock
    private ChatService chatService;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private ChatWebSocketController controller;

    // 채팅 WS 메시지 처리: 정상 처리 후 브로드캐스트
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

        Principal principal = () -> "3";
        controller.handleMessage(input, principal);

        verify(messagingTemplate).convertAndSend("/sub/chats/issue/1", saved);
    }
}
