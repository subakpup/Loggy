package com.c208.loggy.service;

import com.c208.loggy.dto.request.WhiteboardCursorRequest;
import com.c208.loggy.dto.request.WhiteboardStrokeRequest;
import com.c208.loggy.dto.response.WhiteboardResponse;
import com.c208.loggy.dto.response.WhiteboardStrokeResponse;

/**
 * 화이트보드 서비스 인터페이스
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
     * 스트로크 추가
     */
    WhiteboardStrokeResponse addStroke(Long branchId, Long userId, WhiteboardStrokeRequest request);

    /**
     * 스트로크 삭제
     */
    void deleteStroke(Long branchId, Long userId, String strokeId);

    /**
     * 커서 위치 업데이트
     */
    void updateCursor(Long branchId, Long userId, WhiteboardCursorRequest request);

    /**
     * 캔버스 전체 지우기
     */
    void clear(Long branchId, Long userId);
}
