package com.c208.loggy.controller;

import com.c208.loggy.dto.redis.ChatMessageDto;
import com.c208.loggy.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class ChatWebSocketController {

    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * 클라이언트 -> /pub/chats/message 로 메시지 전송
     * 서버 -> /sub/chats/{scopeType}/{scopeId} 로 브로드캐스트
     */
    @MessageMapping("/chats/message")
    public void handleMessage(ChatMessageDto message) {
        // 1. 메시지 처리 (휘발성 or 영구 저장)
        ChatMessageDto savedMessage = chatService.sendMessage(message);

        // 2. 구독자들에게 브로드캐스트
        String destination = String.format("/sub/chats/%s/%d",
                savedMessage.getScopeType().name().toLowerCase(),
                savedMessage.getScopeId());

        messagingTemplate.convertAndSend(destination, savedMessage);
    }
}
