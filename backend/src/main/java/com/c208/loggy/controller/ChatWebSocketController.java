package com.c208.loggy.controller;

import com.c208.loggy.dto.redis.ChatMessageDto;
import com.c208.loggy.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;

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
    public void handleMessage(ChatMessageDto message, Principal principal) {
        // TODO: JWT 완료 후 principal에서 userID 추출
        // Long userId = extractUserId(principal);
        // 현재는 클라이언트가 보낸 userId 사용
        Long userId = message.getUserId();

        // userID가 검증된 메시지로 재생성
        ChatMessageDto validatedMessage = ChatMessageDto.builder()
                .scopeType(message.getScopeType())
                .scopeId(message.getScopeId())
                .userId(userId)  // 서버에서 검증된 userId
                .content(message.getContent())
                .chatType(message.getChatType())
                .refChatId(message.getRefChatId())
                .build();

        // 1. 메시지 처리 (휘발성 or 영구 저장)
        ChatMessageDto savedMessage = chatService.sendMessage(validatedMessage);

        // 2. 구독자들에게 브로드캐스트
        String destination = String.format("/sub/chats/%s/%d",
                savedMessage.getScopeType().name().toLowerCase(),
                savedMessage.getScopeId());

        messagingTemplate.convertAndSend(destination, savedMessage);
    }

    /**
     * Principal에서 userId 추출
     */
    private Long extractUserId(Principal principal) {
        if (principal == null) {
            throw new IllegalArgumentException("인증 정보가 없습니다.");
        }

        return Long.parseLong(principal.getName());
    }
}
