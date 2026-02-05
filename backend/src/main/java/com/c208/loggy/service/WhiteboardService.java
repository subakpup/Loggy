package com.c208.loggy.service;

import com.c208.loggy.dto.request.SignalingMessage;
import com.c208.loggy.dto.response.WhiteboardResponse;
import com.c208.loggy.type.ChatScopeType;

/**
 * 화이트보드 서비스 인터페이스
 * WebRTC 전환 + Scope 지원 (ISSUE/BRANCH)
 */
public interface WhiteboardService {

    /**
     * 화이트보드 세션 생성
     */
    void create(ChatScopeType scopeType, Long scopeId, Long userId);

    /**
     * 화이트보드 상태 조회
     */
    WhiteboardResponse getWhiteboard(ChatScopeType scopeType, Long scopeId, Long userId);

    /**
     * 화이트보드 세션 종료
     */
    void delete(ChatScopeType scopeType, Long scopeId, Long userId);

    /**
     * 화이트보드 입장
     */
    void join(ChatScopeType scopeType, Long scopeId, Long userId);

    /**
     * 화이트보드 퇴장
     */
    void leave(ChatScopeType scopeType, Long scopeId, Long userId);

    /**
     * 시그널링 메시지 중계
     */
    void relaySignaling(ChatScopeType scopeType, Long scopeId, Long userId, SignalingMessage message);
}
