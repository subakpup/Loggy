package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.UserProfileUpdateRequest;
import com.c208.loggy.dto.request.UserStatusChangeRequestDto;
import com.c208.loggy.dto.response.CursorResponse;
import com.c208.loggy.dto.response.UserProfileResponse;
import com.c208.loggy.dto.response.UserSearchResponse;
import com.c208.loggy.dto.response.UserStatusEventResponse;
import com.c208.loggy.dto.response.UserStatusResponseDto;
import com.c208.loggy.entity.User;
import com.c208.loggy.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 사용자 서비스
 * - 프로필 조회/수정, 사용자 검색, 상태 변경 담당
 * - 인증(로그인/로그아웃) 관련 로직은 AuthService에서 처리
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)  // 기본적으로 읽기 전용 트랜잭션, 쓰기 메서드에는 @Transactional 별도 지정
@Slf4j
public class UserService {
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * 내 프로필 조회
     * @param userId 현재 로그인한 사용자 ID (SecurityUtil에서 추출)
     * @return 사용자 프로필 정보 (id, email, displayName, status)
     */
    public UserProfileResponse getMyProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
        return UserProfileResponse.from(user);
    }

    /**
     * 프로필 수정 (displayName 변경)
     * @param userId  현재 로그인한 사용자 ID
     * @param request displayName을 담은 요청 DTO
     * @return 수정된 프로필 정보
     */
    @Transactional
    public UserProfileResponse updateMyProfile(Long userId, UserProfileUpdateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
        user.updateDisplayName(request.getDisplayName());
        log.info("프로필 수정 완료: userId={}, displayName={}", userId, request.getDisplayName());
        return UserProfileResponse.from(user);
    }

    /**
     * 커서 기반 사용자 검색
     * - 이메일 또는 닉네임에 keyword가 포함된 사용자를 검색
     * - size + 1개를 조회하여 다음 페이지 존재 여부(hasNext) 판단
     *
     * @param keyword 검색 키워드
     * @param lastId  이전 페이지의 마지막 사용자 ID (첫 페이지는 0)
     * @param size    한 페이지당 조회할 사용자 수
     * @return 커서 기반 페이징 응답
     */
    public CursorResponse<UserSearchResponse> searchUsers(String keyword, Long lastId, int size) {
        List<User> users = userRepository.searchByKeywordWithCursor(keyword, lastId, PageRequest.of(0, size + 1));
        boolean hasNext = users.size() > size;
        List<UserSearchResponse> content = users.stream()
                .limit(size)
                .map(UserSearchResponse::from)
                .collect(Collectors.toList());
        return CursorResponse.of(content, hasNext);
    }

    /**
     * 사용자 상태 변경 (ONLINE/OFFLINE/MEETING/EMPTY)
     * - AuthService의 로그인/로그아웃 시 자동 상태 변경(goOnline/goOffline)과 별개로,
     *   사용자가 직접 상태를 변경할 때 사용
     *
     * @param userId  현재 로그인한 사용자 ID
     * @param request 변경할 상태를 담은 요청 DTO
     * @return 변경된 상태 정보
     */
    @Transactional
    public UserStatusResponseDto changeStatus(Long userId, UserStatusChangeRequestDto request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
        user.updateStatus(request.getStatus());
        log.info("상태 변경 완료: userId={}, status={}", userId, request.getStatus());

        // 사용자 상태 변경 WebSocket 브로드캐스트
        broadcastUserStatusChange(user);

        return UserStatusResponseDto.of(user.getStatus());
    }

    /**
     * 사용자 상태 변경 WebSocket 브로드캐스트
     */
    private void broadcastUserStatusChange(User user) {
        try {
            UserStatusEventResponse response = UserStatusEventResponse.builder()
                    .userId(user.getId())
                    .status(user.getStatus().name())
                    .displayName(user.getDisplayName())
                    .build();
            messagingTemplate.convertAndSend("/sub/users/status", response);
        } catch (Exception e) {
            log.warn("Failed to broadcast user status change for userId={}", user.getId(), e);
        }
    }
}
