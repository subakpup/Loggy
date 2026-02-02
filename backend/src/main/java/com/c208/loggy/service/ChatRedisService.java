package com.c208.loggy.service;

import com.c208.loggy.dto.redis.ChatMessageDto;
import com.c208.loggy.repository.ChatRepository;
import com.c208.loggy.type.ChatScopeType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatRedisService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final ChatRepository chatRepository;

    // Redis Key pattern
    private static final String CHAT_MESSAGES_KEY = "chat:%s:%d:messages";
    private static final String CHAT_SEQ_KEY = "chat:%s:%d:seq";

    /**
     * 이미 seq가 있는 메시지 저장 (LPUSH만)
     */
    public ChatMessageDto saveMessageWithSeq(ChatMessageDto message) {
        String scopeKey = message.getScopeType().name().toLowerCase();
        String messageKey = String.format(CHAT_MESSAGES_KEY, scopeKey, message.getScopeId());

        redisTemplate.opsForList().leftPush(messageKey, message);
        return message;
    }

    /**
     * 최근 N개 메시지 조회 (LRANGE)
     */
    public List<ChatMessageDto> getRecentMessages(ChatScopeType scopeType, Long scopeId, int count) {
        String scopeKey = scopeType.name().toLowerCase();
        String messagesKey = String.format(CHAT_MESSAGES_KEY, scopeKey, scopeId);

        List<Object> messages = redisTemplate.opsForList().range(messagesKey, 0, count - 1);

        if (messages == null || messages.isEmpty()) {
            return Collections.emptyList();
        }

        return messages.stream()
                .map(obj -> (ChatMessageDto) obj)
                .toList();
    }

    /**
     * 전체 메시지 조회
     */
    public List<ChatMessageDto> getAllMessages(ChatScopeType scopeType, Long scopeId) {
        String scopeKey = scopeType.name().toLowerCase();
        String messagesKey = String.format(CHAT_MESSAGES_KEY, scopeKey, scopeId);

        List<Object> messages = redisTemplate.opsForList().range(messagesKey, 0, -1);

        if (messages == null || messages.isEmpty()) {
            return Collections.emptyList();
        }

        return messages.stream()
                .map(obj -> (ChatMessageDto) obj)
                .toList();
    }

    /**
     * 무한 스크롤: 특정 seq 이후 메시지 조회
     */
    public List<ChatMessageDto> getMessagesAfterSeq(ChatScopeType scopeType, Long scopeId, Long lastSeq) {
        List<ChatMessageDto> allMessages = getAllMessages(scopeType, scopeId);

        return allMessages.stream()
                .filter(msg -> msg.getSeq() > lastSeq)
                .sorted(Comparator.comparing(ChatMessageDto::getSeq))
                .toList();
    }

    /**
     * 채팅방 메시지 전체 삭제 (회의 종료 시 호출)
     */
    public void deleteAllMessages(ChatScopeType scopeType, Long scopeId) {
        String scopeKey = scopeType.name().toLowerCase();
        String messagesKey = String.format(CHAT_MESSAGES_KEY, scopeKey, scopeId);
        String seqKey = String.format(CHAT_SEQ_KEY, scopeKey, scopeId);

        redisTemplate.delete(messagesKey);
        redisTemplate.delete(seqKey);
    }

    /**
     * 현재 시퀀스 번호 조회
     */
    public Long getCurrentSeq(ChatScopeType scopeType, Long scopeId) {
        String scopeKey = scopeType.name().toLowerCase();
        String seqKey = String.format(CHAT_SEQ_KEY, scopeKey, scopeId);

        Object seq = redisTemplate.opsForValue().get(seqKey);
        return seq != null ? Long.valueOf(seq.toString()) : 0L;
    }

    /**
     * 다음 시퀀스 번호 발급 (INCR)
     */
    public Long getNextSeq(ChatScopeType scopeType, Long scopeId) {
        String scopeKey = scopeType.name().toLowerCase();
        String seqKey = String.format(CHAT_SEQ_KEY, scopeKey, scopeId);

        // Redis에 seq가 없는 경우 (서버 재시작 등)
        Boolean hasKey = redisTemplate.hasKey(seqKey);
        if (hasKey == null || !hasKey) {
            // MEETING은 휘발성(Redis only)이므로 DB 조회 생략
            if (scopeType != ChatScopeType.MEETING) {
                // DB에서 해당 scope의 최신 seq 조회
                Long dbMaxSeq = chatRepository
                        .findTopByScopeTypeAndScopeIdOrderBySeqDesc(scopeType, scopeId)
                        .map(chat -> chat.getSeq())
                        .orElse(0L);

                // Redis에 DB의 최신 seq로 초기화
                redisTemplate.opsForValue().setIfAbsent(seqKey, dbMaxSeq);
            } else {
                // MEETING은 0부터 시작
                redisTemplate.opsForValue().setIfAbsent(seqKey, 0L);
            }
        }

        return redisTemplate.opsForValue().increment(seqKey);
    }
}
