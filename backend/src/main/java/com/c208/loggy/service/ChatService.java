package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.redis.ChatMessageDto;
import com.c208.loggy.entity.Chat;
import com.c208.loggy.repository.ChatRepository;
import com.c208.loggy.type.ChatScopeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatRedisService chatRedisService;
    private final ChatRepository chatRepository;

    /**
     * 메시지 전송
     */
    @Transactional
    public ChatMessageDto sendMessage(ChatMessageDto message) {
        if (message.getChatType() != null && message.getScopeType() == ChatScopeType.MEETING) {
            throw new CustomException(ErrorCode.INVALID_CHAT_SCOPE);
        }

        Long nextSeq = chatRedisService.getNextSeq(message.getScopeType(), message.getScopeId());

        // 전송 시간 설정
        ChatMessageDto messageWithSeq = ChatMessageDto.builder()
                .scopeType(message.getScopeType())
                .scopeId(message.getScopeId())
                .userId(message.getUserId())
                .content(message.getContent())
                .chatType(message.getChatType())
                .sendAt(LocalDateTime.now())
                .refChatId(message.getRefChatId())
                .seq(nextSeq)
                .build();

        // chatType이 null이면 휘발성, 아니면 영구 저장
        if (message.getChatType() == null) {
            return chatRedisService.saveMessageWithSeq(messageWithSeq);
        } else {
            return saveToDatabase(messageWithSeq);
        }
    }

    /**
     * DB에 영구 저장(커밋)
     */
    private ChatMessageDto saveToDatabase(ChatMessageDto message) {
        // Entity 생성 및 저장
        Chat chat = Chat.builder()
                .scopeType(message.getScopeType())
                .scopeId(message.getScopeId())
                .userId(message.getUserId())
                .chatType(message.getChatType())
                .content(message.getContent())
                .seq(message.getSeq())  // 이미 발급받은 seq 사용
                .sendAt(message.getSendAt())
                .refChatId(message.getRefChatId())
                .build();

        Chat savedChat = chatRepository.save(chat);

        // 저장된 정보로 DTO 반환
        return ChatMessageDto.builder()
                .scopeType(savedChat.getScopeType())
                .scopeId(savedChat.getScopeId())
                .userId(savedChat.getUserId())
                .content(savedChat.getContent())
                .chatType(savedChat.getChatType())
                .sendAt(savedChat.getSendAt())
                .refChatId(savedChat.getRefChatId())
                .seq(savedChat.getSeq())
                .build();
    }

    /**
     * 채팅 내역 조회 (무한 스크롤)
     * @param lastSeq 마지막으로 받은 seq (0이면 처음부터)
     * @param limit 가져올 개수 (0이면 전체)
     */
    @Transactional(readOnly = true)
    public List<ChatMessageDto> getChatHistoryAfterSeq(
            ChatScopeType scopeType, Long scopeId, Long lastSeq, int limit) {

        // 1. DB에서 커밋된 채팅 조회 (seq > lastSeq)
        List<ChatMessageDto> dbChats = chatRepository
                .findByScopeTypeAndScopeIdAndSeqGreaterThanOrderBySeqAsc(scopeType, scopeId, lastSeq)
                .stream()
                .map(this::toDto)
                .toList();

        // 2. Redis에서 휘발성 채팅 조회 (seq > lastSeq)
        List<ChatMessageDto> redisChats = chatRedisService.getMessagesAfterSeq(scopeType, scopeId,
                lastSeq);

        // 3. 통합 후 seq 기준 정렬
        List<ChatMessageDto> combined = new ArrayList<>(dbChats);
        combined.addAll(redisChats);
        combined.sort(Comparator.comparing(ChatMessageDto::getSeq));

        // 4. limit 적용 (0이면 전체 반환)
        if (limit > 0 && combined.size() > limit) {
            return combined.subList(0, limit);
        }
        return combined;
    }

    /**
     * Entity -> DTO 변환
     */
    private ChatMessageDto toDto(Chat chat) {
        return ChatMessageDto.builder()
                .scopeType(chat.getScopeType())
                .scopeId(chat.getScopeId())
                .userId(chat.getUserId())
                .content(chat.getContent())
                .chatType(chat.getChatType())
                .sendAt(chat.getSendAt())
                .refChatId(chat.getRefChatId())
                .seq(chat.getSeq())
                .build();
    }
}
