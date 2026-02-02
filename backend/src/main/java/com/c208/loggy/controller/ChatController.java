package com.c208.loggy.controller;

import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.redis.ChatMessageDto;
import com.c208.loggy.service.ChatService;
import com.c208.loggy.type.ChatScopeType;
import com.c208.loggy.config.error.ErrorCode;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/chats")
@RequiredArgsConstructor
@Tag(name = "Chat", description = "채팅 API")
public class ChatController {

    private final ChatService chatService;

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponseDto<?>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponseDto.error(ErrorCode.COMMON_INVALID_INPUT));
    }

    /**
     * 채팅 내역 조회 (무한 스크롤)
     * GET /api/v1/chats?scopeType=ISSUE&scopeId=1&lastSeq=0&limit=20
     * limit=0 이면 전체 조회
     */
    @GetMapping
    public ApiResponseDto<List<ChatMessageDto>> getChatHistory(
            @RequestParam ChatScopeType scopeType,
            @RequestParam Long scopeId,
            @RequestParam(defaultValue = "0") Long lastSeq,
            @RequestParam(defaultValue = "0") int limit) {

        List<ChatMessageDto> chatHistory = chatService.getChatHistoryAfterSeq(
                scopeType, scopeId, lastSeq, limit);
        return ApiResponseDto.success(chatHistory);
    }

        /**
         * 메시지 전송 (WebSocket 사용 불가 시)
         * POST /api/v1/chats
         */
    @PostMapping
    public ApiResponseDto<ChatMessageDto> sendMessage(
            @RequestBody ChatMessageDto message
            // TODO: JWT 완료 후 추가
            // , @AuthenticationPrincipal UserDetails userDetails
    ) {
        // TODO: JWT 완료 후 활성화
        // Long userId = Long.parseLong(userDetails.getUsername());
        Long userId = message.getUserId();

        ChatMessageDto validatedMessage = ChatMessageDto.builder()
                .scopeType(message.getScopeType())
                .scopeId(message.getScopeId())
                .userId(userId)  // 서버에서 검증된 userId
                .content(message.getContent())
                .chatType(message.getChatType())
                .refChatId(message.getRefChatId())
                .build();

        ChatMessageDto savedMessage = chatService.sendMessage(validatedMessage);
        return ApiResponseDto.success(savedMessage);
    }

}
