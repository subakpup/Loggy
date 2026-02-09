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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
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
// 기존 세션 조회, 없으면 새로 생성
		DmSession session = dmSessionRepository.findByUser1IdAndUser2Id(user1Id, user2Id)
			.orElseGet(() -> {
				// 세션 생성
				LocalDateTime now = LocalDateTime.now();
				DmSession newSession = DmSession.builder()
					.user1Id(user1Id)
					.user2Id(user2Id)
					.createdAt(now)
					.lastMessageAt(now)
					.build();
				return dmSessionRepository.save(newSession);
			});

		// 양쪽 멤버 존재 여부 확인 및 복구 (나가기 했을 경우를 대비)
		ensureMemberExists(session.getId(), user1Id);
		ensureMemberExists(session.getId(), user2Id);

		return session;
	}

	private void ensureMemberExists(Long sessionId, Long userId) {
		if (dmSessionMemberRepository.findBySessionIdAndUserId(sessionId, userId).isEmpty()) {
			dmSessionMemberRepository.save(DmSessionMember.builder()
				.sessionId(sessionId)
				.userId(userId)
				.build());
		}
	}

	/**
	 * DM 세션 나가기 (목록에서 숨기기)
	 * - DmSessionMember 데이터 삭제
	 */
	@Transactional
	public void leaveSession(Long sessionId, Long userId) {
		validateSessionAccess(sessionId, userId);
		dmSessionMemberRepository.deleteBySessionIdAndUserId(sessionId, userId);
	}

	/**
	 * 내 DM 세션 목록 조회 (최신 메시지순)
	 * - 상대방 정보, 마지막 메시지, 안 읽은 수 포함
	 * - 나간 세션은 제외 (DmSessionMember 기준 조회)
	 */
	@Transactional(readOnly = true)
	public List<DmSessionResponse> getSessionList(Long userId) {
		// 내가 멤버인 세션 ID 목록 조회
		List<Long> mySessionIds = dmSessionMemberRepository.findByUserId(userId)
			.stream()
			.map(DmSessionMember::getSessionId)
			.toList();

		if (mySessionIds.isEmpty()) {
			return List.of();
		}

		// 해당 세션들만 조회 (최신 메시지순 정렬)
		List<DmSession> sessions = dmSessionRepository.findAllById(mySessionIds)
			.stream()
			.sorted((a, b) -> b.getLastMessageAt().compareTo(a.getLastMessageAt()))
			.toList();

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
				.orElse(null);

			long unreadCount = 0;
			if (member != null) {
				unreadCount = member.getLastReadDmId() != null
					? directMessageRepository.countBySessionIdAndIdGreaterThan(
					session.getId(), member.getLastReadDmId())
					: directMessageRepository.countBySessionIdAndIdGreaterThan(
					session.getId(), 0L);
			}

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
	 * - beforeSeq: 해당 seq 이전 메시지 조회 (과거 로딩)
	 * - lastSeq: 해당 seq 이후 메시지 조회 (실시간 업데이트 놓친 경우)
	 * - 둘 다 없으면(초기 로딩): 최신 메시지 조회
	 */
	@Transactional(readOnly = true)
	public List<DmMessageResponse> getMessages(Long sessionId, Integer lastSeq, Integer beforeSeq, int limit, Long userId) {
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
		List<DirectMessage> messages;
		Pageable pageable = PageRequest.of(0, limit);

		if (beforeSeq != null) {
			// 1. 과거 메시지 조회 (역방향: seq < beforeSeq)
			messages = directMessageRepository.findBySessionIdAndSeqLessThanOrderBySeqDesc(sessionId, beforeSeq, pageable);
			// 결과는 내림차순이므로 다시 시간순(오름차순) 정렬 필요
			messages.sort(Comparator.comparing(DirectMessage::getSeq));

		} else if (lastSeq != null && lastSeq > 0) {
			// 2. 미래 메시지 조회 (정방향: seq > lastSeq)
			messages = directMessageRepository.findBySessionIdAndSeqGreaterThanOrderBySeqAsc(sessionId, lastSeq, pageable);

		} else {
			// 3. 초기 로딩 (최신 메시지 N개)
			messages = directMessageRepository.findBySessionIdOrderBySeqDesc(sessionId, pageable);
			// 결과는 내림차순이므로 다시 시간순(오름차순) 정렬 필요
			messages.sort(Comparator.comparing(DirectMessage::getSeq));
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

		// WebSocket으로 양쪽 모두에게 실시간 전달
		Long receiverId = session.getUser1Id().equals(senderId)
			? session.getUser2Id() : session.getUser1Id();

		// 상대방이 나가기 상태라면 멤버 복구 (상대방 채팅방에도 다시 뜨게 됨)
		ensureMemberExists(sessionId, receiverId);

		// 수신자에게 전송
		messagingTemplate.convertAndSend("/sub/dm/" + receiverId, response);
		// 발신자에게도 전송 (자신이 보낸 메시지도 화면에 표시)
		messagingTemplate.convertAndSend("/sub/dm/" + senderId, response);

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
