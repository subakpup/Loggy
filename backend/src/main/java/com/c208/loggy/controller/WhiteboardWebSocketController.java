package com.c208.loggy.controller;

import com.c208.loggy.dto.request.SignalingMessage;
import com.c208.loggy.service.WhiteboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/**
 * 화이트보드 WebSocket 컨트롤러
 * WebRTC 시그널링 메시지 중계
 *
 * Subscribe:
 *   /sub/whiteboard/{branchId} - 시그널링 메시지 수신 (브로드캐스트)
 *   /sub/whiteboard/{branchId}/user/{userId} - 특정 사용자에게 전송된 시그널링 메시지 수신
 *
 * Publish:
 *   /pub/whiteboard/{branchId}/signal - 시그널링 메시지 전송
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class WhiteboardWebSocketController {

    private final WhiteboardService whiteboardService;

    /**
     * 시그널링 메시지 처리 (OFFER, ANSWER, ICE_CANDIDATE)
     * 클라이언트 -> /pub/whiteboard/{branchId}/signal
     * 서버 -> /sub/whiteboard/{branchId} 또는 /sub/whiteboard/{branchId}/user/{targetId}
     */
    @MessageMapping("/whiteboard/{branchId}/signal")
    public void handleSignaling(
            @DestinationVariable Long branchId,
            SignalingMessage message,
            Principal principal) {
        Long userId = extractUserId(principal);
        log.debug("Signaling received for branch {} from user {}: type={}",
                branchId, userId, message.getType());

        whiteboardService.relaySignaling(branchId, userId, message);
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
