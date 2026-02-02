package com.c208.loggy.controller;

import com.c208.loggy.dto.request.DmSendRequest;
import com.c208.loggy.service.DmService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/**
 * DM WebSocket 컨트롤러
 * - 클라이언트 → /pub/dm.send 로 메시지 전송
 * - 서버 → /sub/dm/{receiverId} 로 상대방에게 실시간 전달
 */
@Controller
@RequiredArgsConstructor
public class DmWebSocketController {

	private final DmService dmService;

	/**
	 * DM 메시지 전송 (WebSocket)
	 * - Principal에서 senderId 추출 (JWT 인증)
	 * - DmService에서 DB 저장 + WebSocket 전달까지 처리
	 */
	@MessageMapping("/dm.send")
	public void handleDmMessage(DmSendRequest request, Principal principal) {
		Long senderId = Long.parseLong(principal.getName());
		dmService.sendMessage(request.getSessionId(), senderId, request.getContent());
	}
}
