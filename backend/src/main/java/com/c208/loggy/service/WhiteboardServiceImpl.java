package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.redis.WhiteboardMetaDto;
import com.c208.loggy.dto.redis.WhiteboardStrokeDto;
import com.c208.loggy.dto.request.WhiteboardCursorRequest;
import com.c208.loggy.dto.request.WhiteboardStrokeRequest;
import com.c208.loggy.dto.response.WhiteboardBroadcastResponse;
import com.c208.loggy.dto.response.WhiteboardResponse;
import com.c208.loggy.dto.response.WhiteboardStrokeResponse;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.branch.Branch;
import com.c208.loggy.entity.issue.Issue;
import com.c208.loggy.repository.BranchRepository;
import com.c208.loggy.repository.IssueRepository;
import com.c208.loggy.repository.MeetingMemberRepository;
import com.c208.loggy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 화이트보드 서비스 구현체
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WhiteboardServiceImpl implements WhiteboardService {

    private final WhiteboardRedisService whiteboardRedisService;
    private final BranchRepository branchRepository;
    private final IssueRepository issueRepository;
    private final MeetingMemberRepository meetingMemberRepository;
    private final UserRepository userRepository;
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

        List<WhiteboardStrokeDto> strokes = whiteboardRedisService.getAllStrokes(branchId);
        Set<Long> participants = whiteboardRedisService.getParticipants(branchId);

        return WhiteboardResponse.from(meta, strokes, participants);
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

        // 브로드캐스트
        User user = userRepository.findById(userId).orElse(null);
        String displayName = user != null ? user.getDisplayName() : "Unknown";
        broadcast(branchId, WhiteboardBroadcastResponse.join(userId, displayName));

        log.info("User {} joined whiteboard for branch {}", userId, branchId);
    }

    @Override
    public void leave(Long branchId, Long userId) {
        // 화이트보드가 존재하지 않으면 무시
        if (!whiteboardRedisService.exists(branchId)) {
            return;
        }

        whiteboardRedisService.removeParticipant(branchId, userId);

        // 브로드캐스트
        broadcast(branchId, WhiteboardBroadcastResponse.leave(userId));

        log.info("User {} left whiteboard for branch {}", userId, branchId);
    }

    @Override
    public WhiteboardStrokeResponse addStroke(Long branchId, Long userId, WhiteboardStrokeRequest request) {
        validateBranchAccess(branchId, userId);

        if (!whiteboardRedisService.exists(branchId)) {
            throw new CustomException(ErrorCode.WHITEBOARD_NOT_FOUND);
        }

        // Request -> DTO 변환 (points null 체크)
        List<WhiteboardStrokeDto.PointDto> points = request.getPoints() != null
                ? request.getPoints().stream()
                        .map(p -> WhiteboardStrokeDto.PointDto.builder()
                                .x(p.getX())
                                .y(p.getY())
                                .build())
                        .toList()
                : List.of();

        WhiteboardStrokeDto stroke = WhiteboardStrokeDto.builder()
                .strokeId(request.getStrokeId())
                .userId(userId)
                .tool(request.getTool())
                .color(request.getColor())
                .strokeWidth(request.getStrokeWidth())
                .points(points)
                .createdAt(LocalDateTime.now())
                .build();

        boolean added = whiteboardRedisService.addStroke(branchId, stroke);
        if (!added) {
            log.warn("Stroke limit reached for branch {}", branchId);
            return null; // 추가 실패 시 null 반환, 브로드캐스트 안 함
        }

        WhiteboardStrokeResponse response = WhiteboardStrokeResponse.from(stroke);

        // 브로드캐스트 (추가 성공 시에만)
        broadcast(branchId, WhiteboardBroadcastResponse.strokeAdd(userId, response));

        return response;
    }

    @Override
    public void deleteStroke(Long branchId, Long userId, String strokeId) {
        validateBranchAccess(branchId, userId);

        if (!whiteboardRedisService.exists(branchId)) {
            throw new CustomException(ErrorCode.WHITEBOARD_NOT_FOUND);
        }

        boolean deleted = whiteboardRedisService.deleteStroke(branchId, strokeId);
        if (deleted) {
            // 브로드캐스트
            broadcast(branchId, WhiteboardBroadcastResponse.strokeDelete(userId, strokeId));
        }
    }

    @Override
    public void updateCursor(Long branchId, Long userId, WhiteboardCursorRequest request) {
        // 화이트보드가 존재하지 않으면 무시 (빈번한 호출이므로 예외 대신 무시)
        if (!whiteboardRedisService.exists(branchId)) {
            return;
        }

        Double x = request.getX() != null ? request.getX() : 0.0;
        Double y = request.getY() != null ? request.getY() : 0.0;

        whiteboardRedisService.updateCursor(branchId, userId, x, y);

        // 브로드캐스트
        broadcast(branchId, WhiteboardBroadcastResponse.cursorMove(userId, x, y));
    }

    @Override
    public void clear(Long branchId, Long userId) {
        validateBranchAccess(branchId, userId);

        if (!whiteboardRedisService.exists(branchId)) {
            throw new CustomException(ErrorCode.WHITEBOARD_NOT_FOUND);
        }

        whiteboardRedisService.clearStrokes(branchId);

        // 브로드캐스트
        broadcast(branchId, WhiteboardBroadcastResponse.clear(userId));

        log.info("Whiteboard cleared for branch {} by user {}", branchId, userId);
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
    private void broadcast(Long branchId, WhiteboardBroadcastResponse response) {
        String destination = String.format("/sub/branches/%d/whiteboard", branchId);
        messagingTemplate.convertAndSend(destination, response);
    }
}
