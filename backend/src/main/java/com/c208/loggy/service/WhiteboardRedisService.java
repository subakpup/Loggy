package com.c208.loggy.service;

import com.c208.loggy.dto.redis.WhiteboardMetaDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 화이트보드 Redis 저장소 서비스
 * WebRTC 전환으로 메타/참여자 관리만 유지
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WhiteboardRedisService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    // Redis Key patterns
    private static final String META_KEY = "whiteboard:%d:meta";
    private static final String PARTICIPANTS_KEY = "whiteboard:%d:participants";

    // TTL: 2시간 (초 단위)
    private static final long DEFAULT_TTL_SECONDS = 2 * 60 * 60;

    // ==================== 메타정보 관리 ====================

    /**
     * 화이트보드 메타정보 생성
     */
    public void createMeta(Long branchId, Long userId) {
        String key = String.format(META_KEY, branchId);

        WhiteboardMetaDto meta = WhiteboardMetaDto.builder()
                .branchId(branchId)
                .createdBy(userId)
                .createdAt(LocalDateTime.now())
                .build();

        redisTemplate.opsForValue().set(key, meta);
        refreshTtl(branchId);
    }

    /**
     * 화이트보드 메타정보 조회
     */
    public WhiteboardMetaDto getMeta(Long branchId) {
        String key = String.format(META_KEY, branchId);
        Object value = redisTemplate.opsForValue().get(key);

        if (value == null) {
            return null;
        }

        return convertToObject(value, WhiteboardMetaDto.class);
    }

    /**
     * 화이트보드 존재 여부 확인
     */
    public boolean exists(Long branchId) {
        String key = String.format(META_KEY, branchId);
        Boolean hasKey = redisTemplate.hasKey(key);
        return hasKey != null && hasKey;
    }

    // ==================== 참여자 관리 ====================

    /**
     * 참여자 추가
     */
    public void addParticipant(Long branchId, Long userId) {
        String key = String.format(PARTICIPANTS_KEY, branchId);
        redisTemplate.opsForSet().add(key, userId);
        refreshTtl(branchId);
    }

    /**
     * 참여자 제거
     */
    public void removeParticipant(Long branchId, Long userId) {
        String key = String.format(PARTICIPANTS_KEY, branchId);
        redisTemplate.opsForSet().remove(key, userId);
    }

    /**
     * 모든 참여자 조회
     */
    public Set<Long> getParticipants(Long branchId) {
        String key = String.format(PARTICIPANTS_KEY, branchId);
        Set<Object> members = redisTemplate.opsForSet().members(key);

        if (members == null || members.isEmpty()) {
            return Collections.emptySet();
        }

        return members.stream()
                .map(obj -> {
                    if (obj instanceof Long) {
                        return (Long) obj;
                    } else if (obj instanceof Integer) {
                        return ((Integer) obj).longValue();
                    } else {
                        return Long.parseLong(obj.toString());
                    }
                })
                .collect(java.util.stream.Collectors.toSet());
    }

    /**
     * 참여자 수 조회
     */
    public long getParticipantCount(Long branchId) {
        String key = String.format(PARTICIPANTS_KEY, branchId);
        Long size = redisTemplate.opsForSet().size(key);
        return size != null ? size : 0L;
    }

    // ==================== 세션 관리 ====================

    /**
     * 화이트보드 세션 전체 삭제
     */
    public void deleteWhiteboard(Long branchId) {
        String metaKey = String.format(META_KEY, branchId);
        String participantsKey = String.format(PARTICIPANTS_KEY, branchId);

        redisTemplate.delete(metaKey);
        redisTemplate.delete(participantsKey);
    }

    /**
     * TTL 갱신 (모든 키)
     */
    private void refreshTtl(Long branchId) {
        String metaKey = String.format(META_KEY, branchId);
        String participantsKey = String.format(PARTICIPANTS_KEY, branchId);

        redisTemplate.expire(metaKey, DEFAULT_TTL_SECONDS, TimeUnit.SECONDS);
        redisTemplate.expire(participantsKey, DEFAULT_TTL_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * Object -> 특정 타입으로 변환
     */
    private <T> T convertToObject(Object obj, Class<T> clazz) {
        try {
            if (clazz.isInstance(obj)) {
                return clazz.cast(obj);
            }
            String json = objectMapper.writeValueAsString(obj);
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            log.error("Failed to convert object to {}: {}", clazz.getSimpleName(), e.getMessage());
            throw new RuntimeException("Object conversion failed", e);
        }
    }
}
