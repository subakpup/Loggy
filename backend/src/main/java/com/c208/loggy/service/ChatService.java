package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.redis.ChatMessageDto;
import com.c208.loggy.entity.Chat;
import com.c208.loggy.entity.User;
import com.c208.loggy.repository.ChatRepository;
import com.c208.loggy.repository.UserRepository;
import com.c208.loggy.type.ChatScopeType;
import com.c208.loggy.type.ChatType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatRedisService chatRedisService;
    private final ChatRepository chatRepository;
    private final UserRepository userRepository;

    /**
     * 메시지 전송
     */
    @Transactional
    public ChatMessageDto sendMessage(ChatMessageDto message) {
        // MEETING scope can have ChatType (e.g., SYSTEM), but must be stored in Redis
        if (message.getChatType() != null && message.getScopeType() == ChatScopeType.MEETING && message.getChatType() != ChatType.SYSTEM) {
            throw new CustomException(ErrorCode.INVALID_CHAT_SCOPE);
        }

        validateAnswerMessage(message);

        Long nextSeq = chatRedisService.getNextSeq(message.getScopeType(), message.getScopeId());

        // 발신자 이름 조회
        String userName = userRepository.findById(message.getUserId())
                .map(User::getDisplayName)
                .orElse("Unknown");

        // 전송 시간 설정
        ChatMessageDto messageWithSeq = ChatMessageDto.builder()
                .scopeType(message.getScopeType())
                .scopeId(message.getScopeId())
                .userId(message.getUserId())
                .userName(userName)
                .content(message.getContent())
                .chatType(message.getChatType())
                .sendAt(LocalDateTime.now())
                .refChatId(message.getRefChatId())
                .seq(nextSeq)
                .build();

        // MEETING 스코프는 무조건 Redis에 저장 (휘발성 및 시스템 메시지 포함)
        // 그 외 스코프에서 chatType이 null이면 휘발성(Redis), 아니면 영구 저장(DB)
        if (message.getScopeType() == ChatScopeType.MEETING || message.getChatType() == null) {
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

        // 저장된 정보로 DTO 반환 (userName은 이미 message에 포함되어 있음)
        return ChatMessageDto.builder()
                .id(savedChat.getId())
                .scopeType(savedChat.getScopeType())
                .scopeId(savedChat.getScopeId())
                .userId(savedChat.getUserId())
                .userName(message.getUserName())
                .content(savedChat.getContent())
                .chatType(savedChat.getChatType())
                .sendAt(savedChat.getSendAt())
                .refChatId(savedChat.getRefChatId())
                .seq(savedChat.getSeq())
                .build();
    }

    /**
     * 채팅 내역 조회 (무한 스크롤 통합)
     * - beforeSeq: 과거 데이터 로딩
     * - lastSeq: 미래 데이터 로딩 (실시간)
     * - 둘 다 없으면: 최신 데이터 로딩
     */
    @Transactional(readOnly = true)
    public List<ChatMessageDto> getChatHistory(
            ChatScopeType scopeType, Long scopeId, Long lastSeq, Long beforeSeq, int limit) {

        // 1. MEETING (Redis Only) - Redis는 전체 조회 후 메모리 필터링
        if (scopeType == ChatScopeType.MEETING) {
            List<ChatMessageDto> redis = chatRedisService.getAllMessages(scopeType, scopeId);
            return applyCursor(redis, lastSeq, beforeSeq, limit);
        }

        // 2. ISSUE/BRANCH (Redis + DB 병합)
        List<ChatMessageDto> redis = chatRedisService.getAllMessages(scopeType, scopeId);
        List<Chat> dbChats = fetchDb(scopeType, scopeId, lastSeq, beforeSeq, limit);

        // DB 채팅의 userId 목록으로 User 정보 일괄 조회
        List<Long> userIds = dbChats.stream()
                .map(Chat::getUserId)
                .distinct()
                .toList();
        Map<Long, String> userNameMap = userRepository.findByIdIn(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getDisplayName));

        List<ChatMessageDto> db = dbChats.stream()
                .map(chat -> toDto(chat, userNameMap.getOrDefault(chat.getUserId(), "Unknown")))
                .toList();

        List<ChatMessageDto> merged = mergeBySeq(redis, db);
        return applyCursor(merged, lastSeq, beforeSeq, limit);
    }

    private List<Chat> fetchDb(ChatScopeType scopeType, Long scopeId, Long lastSeq, Long beforeSeq, int limit) {
        Pageable pageable = limit <= 0 ? Pageable.unpaged() : PageRequest.of(0, limit);

        if (beforeSeq != null) {
            return chatRepository.findByScopeTypeAndScopeIdAndSeqLessThanOrderBySeqDesc(
                    scopeType, scopeId, beforeSeq, pageable);
        }
        if (lastSeq != null && lastSeq > 0) {
            return chatRepository.findByScopeTypeAndScopeIdAndSeqGreaterThanOrderBySeqAsc(
                    scopeType, scopeId, lastSeq, pageable);
        }
        return chatRepository.findByScopeTypeAndScopeIdOrderBySeqDesc(scopeType, scopeId, pageable);
    }

    private List<ChatMessageDto> mergeBySeq(List<ChatMessageDto> redis, List<ChatMessageDto> db) {
        Map<Long, ChatMessageDto> map = new HashMap<>();

        for (ChatMessageDto msg : redis) {
            if (msg.getSeq() != null) {
                map.put(msg.getSeq(), msg);
            }
        }
        for (ChatMessageDto msg : db) {
            if (msg.getSeq() != null) {
                map.put(msg.getSeq(), msg); // DB 우선
            }
        }

        return map.values().stream()
                .sorted(Comparator.comparing(ChatMessageDto::getSeq))
                .collect(Collectors.toList());
    }

    private List<ChatMessageDto> applyCursor(List<ChatMessageDto> merged,
                                             Long lastSeq,
                                             Long beforeSeq,
                                             int limit) {
        int effectiveLimit = limit <= 0 ? Integer.MAX_VALUE : limit;
        Stream<ChatMessageDto> stream = merged.stream();

        if (beforeSeq != null) {
            return stream.filter(m -> m.getSeq() < beforeSeq)
                    .sorted(Comparator.comparing(ChatMessageDto::getSeq).reversed())
                    .limit(effectiveLimit)
                    .sorted(Comparator.comparing(ChatMessageDto::getSeq))
                    .collect(Collectors.toList());
        }

        if (lastSeq != null && lastSeq > 0) {
            return stream.filter(m -> m.getSeq() > lastSeq)
                    .sorted(Comparator.comparing(ChatMessageDto::getSeq))
                    .limit(effectiveLimit)
                    .collect(Collectors.toList());
        }

        return stream.sorted(Comparator.comparing(ChatMessageDto::getSeq).reversed())
                .limit(effectiveLimit)
                .sorted(Comparator.comparing(ChatMessageDto::getSeq))
                .collect(Collectors.toList());
    }

    /**
     * ANSWER 메시지 검증
     * - ANSWER는 반드시 refChatId 필요
     * - refChatId는 ANSWER 타입만 사용 가능
     * - 참조 대상은 QUESTION이어야 함
     */
    private void validateAnswerMessage(ChatMessageDto message) {
        // 1. ANSWER인데 refChatId가 없으면 에러
        if (message.getChatType() == ChatType.ANSWER && message.getRefChatId() == null) {
            throw new CustomException(ErrorCode.ANSWER_REQUIRES_REF);
        }

        // 2. refChatId가 있으면 검증 (refChatId는 DB PK)
        if (message.getRefChatId() != null) {
            // 2-1. ANSWER 타입만 refChatId 사용 가능
            if (message.getChatType() != ChatType.ANSWER) {
                throw new CustomException(ErrorCode.INVALID_REF_CHAT);
            }

            Chat refChat = chatRepository.findById(message.getRefChatId())
                    .orElseThrow(() -> new CustomException(ErrorCode.REF_CHAT_NOT_FOUND));

            // 2-2. 참조 대상은 QUESTION이어야 함
            if (refChat.getChatType() != ChatType.QUESTION) {
                throw new CustomException(ErrorCode.INVALID_ANSWER_TARGET);
            }

            // 2-3. 같은 Scope 내에서만 참조 가능 (이미 같은 scope로 조회했으므로 검증 불필요하지만 안전을 위해 유지)
            if (!refChat.getScopeType().equals(message.getScopeType()) || !refChat.getScopeId().equals(message.getScopeId())) {
                throw new CustomException(ErrorCode.CROSS_SCOPE_REF_NOT_ALLOWED);
            }
        }
    }

    /**
     * Entity -> DTO 변환
     */
    private ChatMessageDto toDto(Chat chat, String userName) {
        return ChatMessageDto.builder()
                .id(chat.getId())
                .scopeType(chat.getScopeType())
                .scopeId(chat.getScopeId())
                .userId(chat.getUserId())
                .userName(userName)
                .content(chat.getContent())
                .chatType(chat.getChatType())
                .sendAt(chat.getSendAt())
                .refChatId(chat.getRefChatId())
                .seq(chat.getSeq())
                .build();
    }
}
