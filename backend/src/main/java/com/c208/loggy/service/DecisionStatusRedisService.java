package com.c208.loggy.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DecisionStatusRedisService {
    private static final Duration TTL_PENDING = Duration.ofMinutes(30);
    private static final Duration TTL_DONE = Duration.ofHours(6);

    private final RedisTemplate<String, Object> redisTemplate;

    private String key(Long decisionRecordId) {
        return "decision:" + decisionRecordId;
    }

    public void setPending(Long id) {
        save(id, "PENDING", null, TTL_PENDING);
    }

    public void setProcessing(Long id) {
        save(id, "PROCESSING", null, TTL_PENDING);
    }

    public void setCompleted(Long id) {
        save(id, "COMPLETED", null, TTL_DONE);
    }

    public void setFailed(Long id, String errorMessage) {
        save(id, "FAILED", errorMessage, TTL_DONE);
    }

    private void save(Long id, String status, String errorMessage, Duration ttl) {
        String k = key(id);

        // hash put
        redisTemplate.opsForHash().put(k, "status", status);
        redisTemplate.opsForHash().put(k, "updatedAt", System.currentTimeMillis());
        if (errorMessage != null) {
            redisTemplate.opsForHash().put(k, "errorMessage", errorMessage);
        }

        // TTL
        redisTemplate.expire(k, ttl);
    }

    public Map<Object, Object> getAll(Long id) {
        return redisTemplate.opsForHash().entries(key(id));
    }

    public String getStatus(Long id) {
        Object v = redisTemplate.opsForHash().get(key(id), "status");
        return v == null ? null : v.toString();
    }


    public String getErrorMessage(Long decisionRecordId) {
        Object v = redisTemplate.opsForHash().get(key(decisionRecordId), "errorMessage");
        return v == null ? null : v.toString();
    }

}
