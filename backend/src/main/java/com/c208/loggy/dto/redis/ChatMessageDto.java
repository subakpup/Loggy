package com.c208.loggy.dto.redis;

import com.c208.loggy.type.ChatScopeType;
import com.c208.loggy.type.ChatType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageDto {
    private Long id; // DB PK
    private ChatScopeType scopeType;    // ISSUE, BRANCH
    private Long scopeId;   // issue_id or branch_id
    private Long userId;    // 발신자 ID
    private String userName; // 발신자 이름 (displayName)
    private String content; // 메시지 내용
    private ChatType chatType;  // null = 휘발성, 값 존재 = 영구(커밋)
    private LocalDateTime sendAt;   // 전송 시간
    private Long refChatId; // 참조 채팅 ID (답글용)
    private Long seq;   // 시퀀스 번호 (Redis 생성)
}
