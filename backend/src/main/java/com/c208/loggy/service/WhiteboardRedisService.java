package com.c208.loggy.service;

import com.c208.loggy.dto.redis.WhiteboardMetaDto;
import com.c208.loggy.dto.redis.WhiteboardStrokeDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 화이트보드 Redis 저장소 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WhiteboardRedisService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    // Redis Key patterns
    private static final String META_KEY = "whiteboard:%d:meta";
    private static final String STROKES_KEY = "whiteboard:%d:strokes";
    private static final String PARTICIPANTS_KEY = "whiteboard:%d:participants";
    private static final String CURSOR_KEY = "whiteboard:%d:cursors:%d";

    // TTL: 2시간 (초 단위)
    private static final long DEFAULT_TTL_SECONDS = 2 * 60 * 60;
    // 최대 스트로크 수
    private static final int MAX_STROKES = 1000;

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
                .lastActivityAt(LocalDateTime.now())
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

    /**
     * 마지막 활동 시간 업데이트
     */
    public void updateLastActivity(Long branchId) {
        WhiteboardMetaDto meta = getMeta(branchId);
        if (meta != null) {
            String key = String.format(META_KEY, branchId);
            WhiteboardMetaDto updatedMeta = WhiteboardMetaDto.builder()
                    .branchId(meta.getBranchId())
                    .createdBy(meta.getCreatedBy())
                    .createdAt(meta.getCreatedAt())
                    .lastActivityAt(LocalDateTime.now())
                    .build();
            redisTemplate.opsForValue().set(key, updatedMeta);
            refreshTtl(branchId);
        }
    }

    // ==================== 스트로크 관리 ====================

    /**
     * 스트로크 추가
     */
    public boolean addStroke(Long branchId, WhiteboardStrokeDto stroke) {
        String key = String.format(STROKES_KEY, branchId);

        // 최대 스트로크 수 체크
        Long size = redisTemplate.opsForList().size(key);
        if (size != null && size >= MAX_STROKES) {
            return false;
        }

        redisTemplate.opsForList().rightPush(key, stroke);
        updateLastActivity(branchId);
        return true;
    }

    /**
     * 모든 스트로크 조회
     */
    public List<WhiteboardStrokeDto> getAllStrokes(Long branchId) {
        String key = String.format(STROKES_KEY, branchId);
        List<Object> strokes = redisTemplate.opsForList().range(key, 0, -1);

        if (strokes == null || strokes.isEmpty()) {
            return Collections.emptyList();
        }

        return strokes.stream()
                .map(obj -> convertToObject(obj, WhiteboardStrokeDto.class))
                .toList();
    }

    /**
     * 스트로크 삭제 (strokeId 기준)
     * 전체 리스트를 조회 후 해당 strokeId를 제외하고 다시 저장
     */
    public boolean deleteStroke(Long branchId, String strokeId) {
        String key = String.format(STROKES_KEY, branchId);
        List<WhiteboardStrokeDto> strokes = getAllStrokes(branchId);

        // strokeId가 일치하는 스트로크 존재 여부 확인
        boolean exists = strokes.stream()
                .anyMatch(s -> strokeId.equals(s.getStrokeId()));

        if (!exists) {
            return false;
        }

        // strokeId를 제외한 나머지 스트로크 필터링
        List<WhiteboardStrokeDto> filteredStrokes = strokes.stream()
                .filter(s -> !strokeId.equals(s.getStrokeId()))
                .toList();

        // 기존 리스트 삭제 후 새로 저장
        redisTemplate.delete(key);
        if (!filteredStrokes.isEmpty()) {
            for (WhiteboardStrokeDto stroke : filteredStrokes) {
                redisTemplate.opsForList().rightPush(key, stroke);
            }
            // TTL 재설정
            redisTemplate.expire(key, DEFAULT_TTL_SECONDS, TimeUnit.SECONDS);
        }

        updateLastActivity(branchId);
        return true;
    }

    /**
     * 모든 스트로크 삭제 (캔버스 초기화)
     */
    public void clearStrokes(Long branchId) {
        String key = String.format(STROKES_KEY, branchId);
        redisTemplate.delete(key);
        updateLastActivity(branchId);
    }

    /**
     * 스트로크 개수 조회
     */
    public long getStrokeCount(Long branchId) {
        String key = String.format(STROKES_KEY, branchId);
        Long size = redisTemplate.opsForList().size(key);
        return size != null ? size : 0L;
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

        // 커서 정보도 삭제
        String cursorKey = String.format(CURSOR_KEY, branchId, userId);
        redisTemplate.delete(cursorKey);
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

    // ==================== 커서 관리 ====================

    /**
     * 커서 위치 업데이트
     */
    public void updateCursor(Long branchId, Long userId, Double x, Double y) {
        String key = String.format(CURSOR_KEY, branchId, userId);
        String cursorJson = String.format("{\"x\":%.2f,\"y\":%.2f}", x, y);
        redisTemplate.opsForValue().set(key, cursorJson);
        // 커서는 짧은 TTL (30초)
        redisTemplate.expire(key, 30, TimeUnit.SECONDS);
    }

    /**
     * 커서 위치 조회
     */
    public String getCursor(Long branchId, Long userId) {
        String key = String.format(CURSOR_KEY, branchId, userId);
        Object value = redisTemplate.opsForValue().get(key);
        return value != null ? value.toString() : null;
    }

    // ==================== 세션 관리 ====================

    /**
     * 화이트보드 세션 전체 삭제
     */
    public void deleteWhiteboard(Long branchId) {
        String metaKey = String.format(META_KEY, branchId);
        String strokesKey = String.format(STROKES_KEY, branchId);
        String participantsKey = String.format(PARTICIPANTS_KEY, branchId);

        // 참여자들의 커서 삭제
        Set<Long> participants = getParticipants(branchId);
        for (Long userId : participants) {
            String cursorKey = String.format(CURSOR_KEY, branchId, userId);
            redisTemplate.delete(cursorKey);
        }

        redisTemplate.delete(metaKey);
        redisTemplate.delete(strokesKey);
        redisTemplate.delete(participantsKey);
    }

    /**
     * TTL 갱신 (모든 키)
     */
    private void refreshTtl(Long branchId) {
        String metaKey = String.format(META_KEY, branchId);
        String strokesKey = String.format(STROKES_KEY, branchId);
        String participantsKey = String.format(PARTICIPANTS_KEY, branchId);

        redisTemplate.expire(metaKey, DEFAULT_TTL_SECONDS, TimeUnit.SECONDS);
        redisTemplate.expire(strokesKey, DEFAULT_TTL_SECONDS, TimeUnit.SECONDS);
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
