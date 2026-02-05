package com.c208.loggy.type;

/**
 * WebRTC 시그널링 메시지 타입
 */
public enum SignalingType {
    OFFER,          // SDP Offer
    ANSWER,         // SDP Answer
    ICE_CANDIDATE,  // ICE Candidate
    JOIN,           // 참여자 입장 알림
    LEAVE           // 참여자 퇴장 알림
}
