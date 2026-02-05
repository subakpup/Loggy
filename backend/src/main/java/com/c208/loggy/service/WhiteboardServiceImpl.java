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
import com.c208.loggy.type.SignalingType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * 화이트보드 서비스 구현체
 * WebRTC 전환으로 시그널링 + 세션 관리만 담당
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
    public void create(Long branchId, Long userId) {
        validateBranchAccess(branchId, userId);

        if (whiteboardRedisService.exists(branchId)) {
            throw new CustomException(ErrorCode.WHITEBOARD_ALREADY_EXISTS);
        }

        whiteboardRedisService.createMeta(branchId, userId);
        whiteboardRedisService.addParticipant(branchId, userId);

        log.info("Whiteboard created for branch {} by user {}", branchId, userId);
    }

    @Override
    public WhiteboardResponse getWhiteboard(Long branchId, Long userId) {
        validateBranchAccess(branchId, userId);

        WhiteboardMetaDto meta = whiteboardRedisService.getMeta(branchId);
        if (meta == null) {
            throw new CustomException(ErrorCode.WHITEBOARD_NOT_FOUND);
        }

        Set<Long> participants = whiteboardRedisService.getParticipants(branchId);

        return WhiteboardResponse.from(meta, participants);
    }

    @Override
    public void delete(Long branchId, Long userId) {
        validateBranchAccess(branchId, userId);

        if (!whiteboardRedisService.exists(branchId)) {
            throw new CustomException(ErrorCode.WHITEBOARD_NOT_FOUND);
        }

        whiteboardRedisService.deleteWhiteboard(branchId);
        log.info("Whiteboard deleted for branch {} by user {}", branchId, userId);
    }

    @Override
    public void join(Long branchId, Long userId) {
        validateBranchAccess(branchId, userId);

        if (!whiteboardRedisService.exists(branchId)) {
            throw new CustomException(ErrorCode.WHITEBOARD_NOT_FOUND);
        }

        whiteboardRedisService.addParticipant(branchId, userId);

        // 시그널링: JOIN 메시지를 브로드캐스트하여 다른 참여자들이 새 피어와 연결할 수 있도록 함
        SignalingMessage joinMessage = SignalingMessage.builder()
                .type(SignalingType.JOIN)
                .senderId(userId)
                .targetId(null)  // 전체 브로드캐스트
                .payload(null)
                .build();
        broadcast(branchId, joinMessage);

        log.info("User {} joined whiteboard for branch {}", userId, branchId);
    }

    @Override
    public void leave(Long branchId, Long userId) {
        // 화이트보드가 존재하지 않으면 무시
        if (!whiteboardRedisService.exists(branchId)) {
            return;
        }

        whiteboardRedisService.removeParticipant(branchId, userId);

        // 시그널링: LEAVE 메시지를 브로드캐스트하여 다른 참여자들이 해당 피어 연결을 정리할 수 있도록 함
        SignalingMessage leaveMessage = SignalingMessage.builder()
                .type(SignalingType.LEAVE)
                .senderId(userId)
                .targetId(null)  // 전체 브로드캐스트
                .payload(null)
                .build();
        broadcast(branchId, leaveMessage);

        log.info("User {} left whiteboard for branch {}", userId, branchId);
    }

    @Override
    public void relaySignaling(Long branchId, Long userId, SignalingMessage message) {
        // 메시지 타입 검증
        if (message.getType() == null) {
            log.warn("Signaling message type is null from user {} for branch {}", userId, branchId);
            return;
        }

        // 화이트보드 존재 여부 확인
        if (!whiteboardRedisService.exists(branchId)) {
            log.warn("Whiteboard not found for branch {} when relaying signal from user {}", branchId, userId);
            return;
        }

        // 참여자 여부 확인
        Set<Long> participants = whiteboardRedisService.getParticipants(branchId);
        if (!participants.contains(userId)) {
            log.warn("User {} is not a participant of whiteboard for branch {}", userId, branchId);
            return;
        }

        // 발신자 ID를 서버에서 검증된 값으로 설정
        message.setSenderId(userId);

        if (message.getTargetId() != null) {
            // 특정 사용자에게만 전송
            String destination = String.format("/sub/whiteboard/%d/user/%d", branchId, message.getTargetId());
            messagingTemplate.convertAndSend(destination, message);
            log.debug("Signaling {} from {} to {} for branch {}",
                    message.getType(), userId, message.getTargetId(), branchId);
        } else {
            // 전체 브로드캐스트
            broadcast(branchId, message);
            log.debug("Signaling {} broadcast from {} for branch {}",
                    message.getType(), userId, branchId);
        }
    }

    /**
     * 브랜치 접근 권한 검증 (회의 참여자인지 확인)
     */
    private void validateBranchAccess(Long branchId, Long userId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new CustomException(ErrorCode.BRANCH_NOT_FOUND));

        Issue issue = issueRepository.findById(branch.getIssueId())
                .orElseThrow(() -> new CustomException(ErrorCode.ISSUE_NOT_FOUND));

        if (!meetingMemberRepository.existsByMeetingIdAndUserId(issue.getMeetingId(), userId)) {
            throw new CustomException(ErrorCode.WHITEBOARD_ACCESS_DENIED);
        }
    }

    /**
     * WebSocket 브로드캐스트
     */
    private void broadcast(Long branchId, SignalingMessage message) {
        String destination = String.format("/sub/whiteboard/%d", branchId);
        messagingTemplate.convertAndSend(destination, message);
    }
}
