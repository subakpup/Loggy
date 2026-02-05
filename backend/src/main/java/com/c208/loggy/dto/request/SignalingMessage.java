package com.c208.loggy.dto.request;

import com.c208.loggy.type.SignalingType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * WebRTC 시그널링 메시지 DTO
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignalingMessage {
    private SignalingType type;     // 메시지 타입
    private Long senderId;          // 발신자 ID (서버에서 설정)
    private Long targetId;          // 수신자 ID (null이면 전체 브로드캐스트)
    private Object payload;         // SDP 또는 ICE Candidate JSON
}
