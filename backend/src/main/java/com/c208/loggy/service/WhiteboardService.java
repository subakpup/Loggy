package com.c208.loggy.service;

import com.c208.loggy.dto.request.SignalingMessage;
import com.c208.loggy.dto.response.WhiteboardResponse;

/**
 * 화이트보드 서비스 인터페이스
 * WebRTC 전환으로 시그널링 + 세션 관리만 담당
 */
public interface WhiteboardService {

    /**
     * 화이트보드 세션 생성
     */
    void create(Long branchId, Long userId);

    /**
     * 화이트보드 상태 조회
     */
    WhiteboardResponse getWhiteboard(Long branchId, Long userId);

    /**
     * 화이트보드 세션 종료
     */
    void delete(Long branchId, Long userId);

    /**
     * 화이트보드 입장
     */
    void join(Long branchId, Long userId);

    /**
     * 화이트보드 퇴장
     */
    void leave(Long branchId, Long userId);

    /**
     * 시그널링 메시지 중계
     */
    void relaySignaling(Long branchId, Long userId, SignalingMessage message);
}
