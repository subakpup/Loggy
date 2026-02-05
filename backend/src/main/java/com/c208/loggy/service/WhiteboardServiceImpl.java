package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.redis.WhiteboardMetaDto;
import com.c208.loggy.dto.request.SignalingMessage;
import com.c208.loggy.dto.response.WhiteboardResponse;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.repository.BranchRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingMemberRepository;
import com.c208.loggy.type.ChatScopeType;
import com.c208.loggy.type.SignalingType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * 화이트보드 서비스 구현체
 * WebRTC 시그널링 + 세션 관리
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WhiteboardServiceImpl implements WhiteboardService {

    private final WhiteboardRedisService whiteboardRedisService;
    private final BranchRepository branchRepository;
    private final IssueRepository issueRepository;
    private final MeetingMemberRepository meetingMemberRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public void create(ChatScopeType scopeType, Long scopeId, Long userId) {
        validateAccess(scopeType, scopeId, userId);

        if (whiteboardRedisService.exists(scopeType, scopeId)) {
            throw new CustomException(ErrorCode.WHITEBOARD_ALREADY_EXISTS);
        }

        whiteboardRedisService.createMeta(scopeType, scopeId, userId);
        whiteboardRedisService.addParticipant(scopeType, scopeId, userId);

        log.info("Whiteboard created for {} {} by user {}", scopeType, scopeId, userId);
    }

    @Override
    public WhiteboardResponse getWhiteboard(ChatScopeType scopeType, Long scopeId, Long userId) {
        validateAccess(scopeType, scopeId, userId);

        WhiteboardMetaDto meta = whiteboardRedisService.getMeta(scopeType, scopeId);
        if (meta == null) {
            throw new CustomException(ErrorCode.WHITEBOARD_NOT_FOUND);
        }

        Set<Long> participants = whiteboardRedisService.getParticipants(scopeType, scopeId);

        return WhiteboardResponse.from(meta, participants);
    }

    @Override
    public void delete(ChatScopeType scopeType, Long scopeId, Long userId) {
        validateAccess(scopeType, scopeId, userId);

        if (!whiteboardRedisService.exists(scopeType, scopeId)) {
            throw new CustomException(ErrorCode.WHITEBOARD_NOT_FOUND);
        }

        whiteboardRedisService.deleteWhiteboard(scopeType, scopeId);
        log.info("Whiteboard deleted for {} {} by user {}", scopeType, scopeId, userId);
    }

    @Override
    public void join(ChatScopeType scopeType, Long scopeId, Long userId) {
        validateAccess(scopeType, scopeId, userId);

        if (!whiteboardRedisService.exists(scopeType, scopeId)) {
            throw new CustomException(ErrorCode.WHITEBOARD_NOT_FOUND);
        }

        whiteboardRedisService.addParticipant(scopeType, scopeId, userId);

        // 시그널링: JOIN 메시지 브로드캐스트
        SignalingMessage joinMessage = SignalingMessage.builder()
                .type(SignalingType.JOIN)
                .senderId(userId)
                .targetId(null)
                .payload(null)
                .build();
        broadcast(scopeType, scopeId, joinMessage);

        log.info("User {} joined whiteboard for {} {}", userId, scopeType, scopeId);
    }

    @Override
    public void leave(ChatScopeType scopeType, Long scopeId, Long userId) {
        if (!whiteboardRedisService.exists(scopeType, scopeId)) {
            return;
        }

        whiteboardRedisService.removeParticipant(scopeType, scopeId, userId);

        // 시그널링: LEAVE 메시지 브로드캐스트
        SignalingMessage leaveMessage = SignalingMessage.builder()
                .type(SignalingType.LEAVE)
                .senderId(userId)
                .targetId(null)
                .payload(null)
                .build();
        broadcast(scopeType, scopeId, leaveMessage);

        log.info("User {} left whiteboard for {} {}", userId, scopeType, scopeId);
    }

    @Override
    public void relaySignaling(ChatScopeType scopeType, Long scopeId, Long userId, SignalingMessage message) {
        log.info("[Signaling] Received: type={}, senderId={}, targetId={}, from user {}",
                message.getType(), message.getSenderId(), message.getTargetId(), userId);

        if (message.getType() == null) {
            log.warn("[Signaling] Message type is null, ignoring");
            return;
        }

        // JOIN 타입: 자동으로 화이트보드 생성 및 참여자 추가
        if (message.getType() == SignalingType.JOIN) {
            try {
                validateAccess(scopeType, scopeId, userId);
            } catch (CustomException e) {
                log.warn("[Signaling] Access denied for user {} to whiteboard {} {}", userId, scopeType, scopeId);
                return;
            }

            // 화이트보드가 없으면 자동 생성
            if (!whiteboardRedisService.exists(scopeType, scopeId)) {
                whiteboardRedisService.createMeta(scopeType, scopeId, userId);
                log.info("[Signaling] Whiteboard auto-created for {} {} by user {}", scopeType, scopeId, userId);
            }

            // 참여자 추가
            whiteboardRedisService.addParticipant(scopeType, scopeId, userId);
            Set<Long> participants = whiteboardRedisService.getParticipants(scopeType, scopeId);
            log.info("[Signaling] User {} joined whiteboard {} {}, current participants: {}",
                    userId, scopeType, scopeId, participants);

            // JOIN 브로드캐스트
            message.setSenderId(userId);
            String destination = String.format("/sub/whiteboard/%s/%d", scopeType.name().toLowerCase(), scopeId);
            log.info("[Signaling] Broadcasting JOIN to {}", destination);
            broadcast(scopeType, scopeId, message);
            return;
        }

        // LEAVE 타입: 참여자 제거
        if (message.getType() == SignalingType.LEAVE) {
            if (whiteboardRedisService.exists(scopeType, scopeId)) {
                whiteboardRedisService.removeParticipant(scopeType, scopeId, userId);
                log.info("[Signaling] User {} left whiteboard {} {} via WebSocket", userId, scopeType, scopeId);

                message.setSenderId(userId);
                broadcast(scopeType, scopeId, message);
            }
            return;
        }

        // 기타 시그널링 (OFFER, ANSWER, ICE_CANDIDATE)
        if (!whiteboardRedisService.exists(scopeType, scopeId)) {
            log.warn("[Signaling] Whiteboard not found for {} {}", scopeType, scopeId);
            return;
        }

        Set<Long> participants = whiteboardRedisService.getParticipants(scopeType, scopeId);
        log.info("[Signaling] Checking participant: user={}, participants={}", userId, participants);

        if (!participants.contains(userId)) {
            log.warn("[Signaling] User {} is not a participant of whiteboard for {} {}", userId, scopeType, scopeId);
            return;
        }

        message.setSenderId(userId);

        if (message.getTargetId() != null) {
            // 특정 사용자에게 전송
            String destination = String.format("/sub/whiteboard/%s/%d/user/%d",
                    scopeType.name().toLowerCase(), scopeId, message.getTargetId());
            log.info("[Signaling] Sending {} to specific user: {}", message.getType(), destination);
            messagingTemplate.convertAndSend(destination, message);
        } else {
            // 브로드캐스트
            String destination = String.format("/sub/whiteboard/%s/%d", scopeType.name().toLowerCase(), scopeId);
            log.info("[Signaling] Broadcasting {} to {}", message.getType(), destination);
            broadcast(scopeType, scopeId, message);
        }
    }

    /**
     * 접근 권한 검증
     */
    private void validateAccess(ChatScopeType scopeType, Long scopeId, Long userId) {
        if (scopeType == ChatScopeType.BRANCH) {
            Branch branch = branchRepository.findById(scopeId)
                    .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));
            Issue issue = issueRepository.findById(branch.getIssueId())
                    .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
            
            if (!meetingMemberRepository.existsByMeetingIdAndUserId(issue.getMeetingId(), userId)) {
                throw new CustomException(ErrorCode.WHITEBOARD_ACCESS_DENIED);
            }
        } else if (scopeType == ChatScopeType.ISSUE) {
            Issue issue = issueRepository.findById(scopeId)
                    .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));
            
            if (!meetingMemberRepository.existsByMeetingIdAndUserId(issue.getMeetingId(), userId)) {
                throw new CustomException(ErrorCode.WHITEBOARD_ACCESS_DENIED);
            }
        } else {
           // MEETING 등 미지원 scopeType
           throw new CustomException(ErrorCode.WHITEBOARD_ACCESS_DENIED);
        }
    }

    /**
     * WebSocket 브로드캐스트
     */
    private void broadcast(ChatScopeType scopeType, Long scopeId, SignalingMessage message) {
        String destination = String.format("/sub/whiteboard/%s/%d", scopeType.name().toLowerCase(), scopeId);
        messagingTemplate.convertAndSend(destination, message);
    }
}
