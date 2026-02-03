package com.c208.loggy.config;

import com.c208.loggy.config.security.jwt.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.security.Principal;

/**
 * STOMP 메시지에서 JWT 토큰을 추출하여 인증 처리하는 인터셉터
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            // CONNECT 시 Authorization 헤더에서 토큰 추출
            String authHeader = accessor.getFirstNativeHeader("Authorization");

            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);

                try {
                    if (jwtTokenProvider.validateToken(token)) {
                        Long userId = jwtTokenProvider.getUserIdFromToken(token);
                        String userIdStr = String.valueOf(userId);

                        // Principal 설정 (userId를 name으로 사용)
                        Principal principal = () -> userIdStr;
                        accessor.setUser(principal);

                        log.debug("STOMP CONNECT 인증 성공: userId={}", userId);
                    }
                } catch (Exception e) {
                    log.error("STOMP CONNECT 인증 실패: {}", e.getMessage());
                }
            } else {
                log.warn("STOMP CONNECT: Authorization 헤더 없음");
            }
        }

        return message;
    }
}
