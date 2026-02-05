package com.c208.loggy.type;

/**
 * 화이트보드 WebSocket 이벤트 타입
 */
public enum WhiteboardEventType {
    STROKE_ADD,     // 스트로크 추가
    STROKE_DELETE,  // 스트로크 삭제
    CURSOR_MOVE,    // 커서 이동
    CLEAR,          // 캔버스 전체 지우기
    JOIN,           // 참여자 입장
    LEAVE           // 참여자 퇴장
}
