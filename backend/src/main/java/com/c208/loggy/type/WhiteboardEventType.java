package com.c208.loggy.type;

/**
 * 화이트보드 WebSocket 이벤트 타입
 * WebRTC 전환으로 JOIN/LEAVE만 유지
 */
public enum WhiteboardEventType {
    JOIN,           // 참여자 입장
    LEAVE           // 참여자 퇴장
}
