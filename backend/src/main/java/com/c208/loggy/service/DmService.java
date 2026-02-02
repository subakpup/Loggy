package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.response.DmMessageResponse;
import com.c208.loggy.dto.response.DmSessionResponse;
import com.c208.loggy.entity.User;
import com.c208.loggy.entity.dm.DirectMessage;
import com.c208.loggy.entity.dm.DmSession;
import com.c208.loggy.entity.dm.DmSessionMember;
import com.c208.loggy.repository.DirectMessageRepository;
import com.c208.loggy.repository.DmSessionMemberRepository;
import com.c208.loggy.repository.DmSessionRepository;
import com.c208.loggy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DM(Direct Message) 비즈니스 로직
 * - 세션 생성/조회, 메시지 전송/조회, 읽음 처리
 * - Redis 사용 안 함 (모든 메시지 DB 영구 저장)
 * - 실시간 전달은 WebSocket(STOMP) 사용
 */
@Service
@RequiredArgsConstructor
public class DmService {

	private final DmSessionRepository dmSessionRepository;
	private final DmSessionMemberRepository dmSessionMemberRepository;
	private final DirectMessageRepository directMessageRepository;
	private final UserRepository userRepository;
	private final SimpMessagingTemplate messagingTemplate;

	/**
	 * DM 세션 생성 또는 기존 세션 반환
	 * - 두 유저 간 세션이 이미 있으면 기존 세션 반환
	 * - 없으면 새로 생성 (user1Id < user2Id 보장)
	 */
	@Transactional
	public DmSession createOrGetSession(Long userId, Long targetUserId) {
		// 자기 자신에게 DM 불가
		if (userId.equals(targetUserId)) {
			throw new CustomException(ErrorCode.DM_SELF_MESSAGE);
		}

		// 대상 유저 존재 확인
		userRepository.findById(targetUserId)
			.orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

		// user1Id < user2Id 보장
		Long user1Id = Math.min(userId, targetUserId);
		Long user2Id = Math.max(userId, targetUserId);

		// 기존 세션 조회, 없으면 새로 생성
		return dmSessionRepository.findByUser1IdAndUser2Id(user1Id, user2Id)
			.orElseGet(() -> {
				// 세션 생성
				LocalDateTime now = LocalDateTime.now();
				DmSession session = DmSession.builder()
					.user1Id(user1Id)
					.user2Id(user2Id)
					.createdAt(now)
					.lastMessageAt(now)
					.build();
				DmSession saved = dmSessionRepository.save(session);

				// 양쪽 멤버 생성
				dmSessionMemberRepository.save(DmSessionMember.builder()
					.sessionId(saved.getId())
					.userId(user1Id)
					.build());
				dmSessionMemberRepository.save(DmSessionMember.builder()
					.sessionId(saved.getId())
					.userId(user2Id)
					.build());

				return saved;
			});
	}

	/**
	 * 내 DM 세션 목록 조회 (최신 메시지순)
	 * - 상대방 정보, 마지막 메시지, 안 읽은 수 포함
	 */
	@Transactional(readOnly = true)
	public List<DmSessionResponse> getSessionList(Long userId) {
		List<DmSession> sessions = dmSessionRepository
			.findByUser1IdOrUser2IdOrderByLastMessageAtDesc(userId, userId);

		return sessions.stream().map(session -> {
			// 상대방 ID 추출
			Long otherUserId = session.getUser1Id().equals(userId)
				? session.getUser2Id() : session.getUser1Id();

			// 상대방 이름 조회
			User otherUser = userRepository.findById(otherUserId)
				.orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

			// 마지막 메시지 조회
			String lastMessage = directMessageRepository
				.findTopBySessionIdOrderBySeqDesc(session.getId())
				.map(DirectMessage::getContent)
				.orElse(null);

			// 안 읽은 메시지 수 계산
			DmSessionMember member = dmSessionMemberRepository
				.findBySessionIdAndUserId(session.getId(), userId)
				.orElseThrow(() -> new CustomException(ErrorCode.DM_SESSION_NOT_FOUND));

			long unreadCount = member.getLastReadDmId() != null
				? directMessageRepository.countBySessionIdAndIdGreaterThan(
				session.getId(), member.getLastReadDmId())
				: directMessageRepository.countBySessionIdAndIdGreaterThan(
				session.getId(), 0L);

			return DmSessionResponse.builder()
				.sessionId(session.getId())
				.otherUserId(otherUserId)
				.otherUserName(otherUser.getDisplayName())
				.lastMessage(lastMessage)
				.lastMessageAt(session.getLastMessageAt())
				.unreadCount(unreadCount)
				.build();
		}).toList();
	}

	/**
	 * DM 메시지 조회 (커서 기반 페이징)
	 * - lastSeq 이후 메시지를 limit개 반환
	 * - 상대방의 last_read_dm_id로 isRead 계산
	 */
	@Transactional(readOnly = true)
	public List<DmMessageResponse> getMessages(Long sessionId, Integer lastSeq, int limit, Long userId) {
		// 세션 접근 권한 확인
		validateSessionAccess(sessionId, userId);

		// 상대방의 last_read_dm_id 조회 (내가 보낸 메시지의 읽음 판단용)
		DmSession session = dmSessionRepository.findById(sessionId)
			.orElseThrow(() -> new CustomException(ErrorCode.DM_SESSION_NOT_FOUND));

		Long otherUserId = session.getUser1Id().equals(userId)
			? session.getUser2Id() : session.getUser1Id();

		Long otherLastReadDmId = dmSessionMemberRepository
			.findBySessionIdAndUserId(sessionId, otherUserId)
			.map(DmSessionMember::getLastReadDmId)
			.orElse(null);

		// 메시지 조회
		List<DirectMessage> messages = directMessageRepository
			.findBySessionIdAndSeqGreaterThanOrderBySeqAsc(sessionId, lastSeq);

		// limit 적용
		if (limit > 0 && messages.size() > limit) {
			messages = messages.subList(0, limit);
		}

		return messages.stream()
			.map(msg -> DmMessageResponse.from(msg, otherLastReadDmId))
			.toList();
	}

	/**
	 * DM 메시지 전송
	 * 1. seq 채번 → 2. DB 저장 → 3. last_message_at 갱신 → 4. WebSocket 전달
	 */
	@Transactional
	public DmMessageResponse sendMessage(Long sessionId, Long senderId, String content) {
		// 세션 존재 확인 + 접근 권한 확인
		DmSession session = dmSessionRepository.findById(sessionId)
			.orElseThrow(() -> new CustomException(ErrorCode.DM_SESSION_NOT_FOUND));
		validateSessionAccess(sessionId, senderId);

		// seq 채번 (현재 max seq + 1)
		int nextSeq = directMessageRepository.findTopBySessionIdOrderBySeqDesc(sessionId)
			.map(msg -> msg.getSeq() + 1)
			.orElse(1);

		// DB 저장
		LocalDateTime now = LocalDateTime.now();
		DirectMessage message = DirectMessage.builder()
			.sessionId(sessionId)
			.senderId(senderId)
			.content(content)
			.seq(nextSeq)
			.sendAt(now)
			.build();
		DirectMessage saved = directMessageRepository.save(message);

		// last_message_at 갱신
		session.updateLastMessageAt(now);

		// 응답 DTO 생성
		DmMessageResponse response = DmMessageResponse.from(saved, null);

		// WebSocket으로 상대방에게 실시간 전달
		Long receiverId = session.getUser1Id().equals(senderId)
			? session.getUser2Id() : session.getUser1Id();
		messagingTemplate.convertAndSend("/sub/dm/" + receiverId, response);

		return response;
	}

	/**
	 * 읽음 처리 (DM창 진입 시 호출)
	 * - 해당 세션의 마지막 메시지 ID로 last_read_dm_id 업데이트
	 */
	@Transactional
	public void markAsRead(Long sessionId, Long userId) {
		validateSessionAccess(sessionId, userId);

		// 세션의 마지막 메시지 조회
		directMessageRepository.findTopBySessionIdOrderBySeqDesc(sessionId)
			.ifPresent(lastMessage -> {
				DmSessionMember member = dmSessionMemberRepository
					.findBySessionIdAndUserId(sessionId, userId)
					.orElseThrow(() -> new CustomException(ErrorCode.DM_SESSION_NOT_FOUND));
				member.updateLastReadDmId(lastMessage.getId());
			});
	}

	/**
	 * 세션 접근 권한 확인
	 * - 해당 세션의 참여자인지 검증
	 */
	private void validateSessionAccess(Long sessionId, Long userId) {
		dmSessionMemberRepository.findBySessionIdAndUserId(sessionId, userId)
			.orElseThrow(() -> new CustomException(ErrorCode.DM_SESSION_ACCESS_DENIED));
	}
}
