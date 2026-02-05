package com.c208.loggy.controller;

import com.c208.loggy.dto.request.WhiteboardCursorRequest;
import com.c208.loggy.dto.request.WhiteboardStrokeDeleteRequest;
import com.c208.loggy.dto.request.WhiteboardStrokeRequest;
import com.c208.loggy.service.WhiteboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/**
 * 화이트보드 WebSocket 컨트롤러
 *
 * Subscribe: /sub/branches/{branchId}/whiteboard - 실시간 이벤트 수신
 * Publish: /pub/whiteboard/{branchId}/stroke - 스트로크 추가
 * Publish: /pub/whiteboard/{branchId}/stroke/delete - 스트로크 삭제
 * Publish: /pub/whiteboard/{branchId}/cursor - 커서 위치 업데이트
 * Publish: /pub/whiteboard/{branchId}/clear - 캔버스 전체 지우기
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class WhiteboardWebSocketController {

    private final WhiteboardService whiteboardService;

    /**
     * 스트로크 추가
     * 클라이언트 -> /pub/whiteboard/{branchId}/stroke
     * 서버 -> /sub/branches/{branchId}/whiteboard 로 브로드캐스트
     */
    @MessageMapping("/whiteboard/{branchId}/stroke")
    public void handleStroke(
            @DestinationVariable Long branchId,
            WhiteboardStrokeRequest request,
            Principal principal) {
        Long userId = extractUserId(principal);
        log.debug("Stroke received for branch {} from user {}", branchId, userId);
        whiteboardService.addStroke(branchId, userId, request);
    }

    /**
     * 스트로크 삭제
     * 클라이언트 -> /pub/whiteboard/{branchId}/stroke/delete
     * 서버 -> /sub/branches/{branchId}/whiteboard 로 브로드캐스트
     */
    @MessageMapping("/whiteboard/{branchId}/stroke/delete")
    public void handleStrokeDelete(
            @DestinationVariable Long branchId,
            WhiteboardStrokeDeleteRequest request,
            Principal principal) {
        Long userId = extractUserId(principal);
        log.debug("Stroke delete request for branch {} from user {}: strokeId={}",
                branchId, userId, request.getStrokeId());
        whiteboardService.deleteStroke(branchId, userId, request.getStrokeId());
    }

    /**
     * 커서 위치 업데이트
     * 클라이언트 -> /pub/whiteboard/{branchId}/cursor
     * 서버 -> /sub/branches/{branchId}/whiteboard 로 브로드캐스트
     */
    @MessageMapping("/whiteboard/{branchId}/cursor")
    public void handleCursor(
            @DestinationVariable Long branchId,
            WhiteboardCursorRequest request,
            Principal principal) {
        Long userId = extractUserId(principal);
        whiteboardService.updateCursor(branchId, userId, request);
    }

    /**
     * 캔버스 전체 지우기
     * 클라이언트 -> /pub/whiteboard/{branchId}/clear
     * 서버 -> /sub/branches/{branchId}/whiteboard 로 브로드캐스트
     */
    @MessageMapping("/whiteboard/{branchId}/clear")
    public void handleClear(
            @DestinationVariable Long branchId,
            Principal principal) {
        Long userId = extractUserId(principal);
        log.info("Clear request for branch {} from user {}", branchId, userId);
        whiteboardService.clear(branchId, userId);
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
