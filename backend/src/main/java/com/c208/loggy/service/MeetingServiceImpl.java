package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.entity.meeting.*;
import com.c208.loggy.repository.*;
import com.c208.loggy.type.*;
import com.c208.loggy.dto.request.MeetingCreateRequest;
import com.c208.loggy.dto.response.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeetingServiceImpl implements MeetingService {

    private final MeetingRepository meetingRepository;
    private final MeetingMemberRepository meetingMemberRepository;

    /**
     * 회의를 생성하고 생성자를 OWNER, 참여자를 MEMBER로 등록한다.
     */
    @Override
    @Transactional
    public MeetingResponse create(Long teamId, Long userId, MeetingCreateRequest request) {
        Meeting meeting = Meeting.builder()
                .teamId(teamId)
                .owner(userId)
                .name(request.getName())
                .build();
        meetingRepository.save(meeting);

        // 생성자를 OWNER로 추가
        MeetingMember owner = MeetingMember.builder()
                .meetingId(meeting.getId())
                .userId(userId)
                .role(MeetingMemberRole.OWNER)
                .build();
        meetingMemberRepository.save(owner);

        // 참여자들을 MEMBER로 추가
        for (Long participantId : request.getParticipantIds()) {
            if (!participantId.equals(userId)) {
                MeetingMember member = MeetingMember.builder()
                        .meetingId(meeting.getId())
                        .userId(participantId)
                        .role(MeetingMemberRole.MEMBER)
                        .build();
                meetingMemberRepository.save(member);
            }
        }

        return MeetingResponse.from(meeting);
    }

    /**
     * 팀 기준 회의 목록을 최신순으로 조회한다.
     */
    @Override
    public List<MeetingListResponse> findByTeamId(Long teamId) {
        List<Meeting> meetings = meetingRepository.findByTeamIdOrderByCreatedAtDesc(teamId);
        if (meetings.isEmpty()) {
            return List.of();
        }

        List<Long> meetingIds = meetings.stream().map(Meeting::getId).toList();
        Map<Long, Long> counts = meetingMemberRepository.countByMeetingIdIn(meetingIds).stream()
                .collect(Collectors.toMap(
                        MeetingMemberRepository.MeetingMemberCountView::getMeetingId,
                        MeetingMemberRepository.MeetingMemberCountView::getMemberCount));

        return meetings.stream()
                .map(m -> MeetingListResponse.from(
                        m,
                        counts.getOrDefault(m.getId(), 0L).intValue()))
                .collect(Collectors.toList());
    }

    /**
     * 회의 상세 정보를 조회하고 참여자 응답을 구성한다.
     */
    @Override
    public MeetingDetailResponse findById(Long meetingId) {
        Meeting meeting = meetingRepository.findByIdWithMembers(meetingId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_FOUND));

        List<MeetingMemberResponse> memberResponses = meeting.getMembers().stream()
                .map(m -> MeetingMemberResponse.builder()
                        .userId(m.getUserId())
                        .displayName("User" + m.getUserId()) // TODO: UserService 연동
                        .role(m.getRole().name())
                        .status("ONLINE")
                        .build())
                .collect(Collectors.toList());

        return MeetingDetailResponse.builder()
                .id(meeting.getId())
                .ownerId(meeting.getOwner())
                .name(meeting.getName())
                .status(meeting.getStatus().name())
                .createdAt(meeting.getCreatedAt())
                .startedAt(meeting.getStartedAt())
                .finishedAt(meeting.getFinishedAt())
                .members(memberResponses)
                .build();
    }

    /**
     * 사용자 회의 참여 여부를 검증한다.
     */
    @Override
    public void join(Long meetingId, Long userId) {
        if (!meetingMemberRepository.existsByMeetingIdAndUserId(meetingId, userId)) {
            throw new CustomException(ErrorCode.MEETING_NOT_MEMBER);
        }
    }

    /**
     * Owner 권한으로 회의를 시작 상태로 전환한다.
     */
    @Override
    @Transactional
    public void start(Long meetingId, Long userId) {
        Meeting meeting = getMeetingWithOwnerCheck(meetingId, userId);
        if (meeting.getStatus() != MeetingStatus.CREATED) {
            throw new CustomException(ErrorCode.MEETING_ALREADY_STARTED);
        }
        meeting.start();
    }

    /**
     * Owner 권한으로 회의를 종료하고 종료 응답을 반환한다.
     */
    @Override
    @Transactional
    public MeetingResponse end(Long meetingId, Long userId) {
        Meeting meeting = getMeetingWithOwnerCheck(meetingId, userId);
        if (meeting.getStatus() == MeetingStatus.FINISHED) {
            throw new CustomException(ErrorCode.MEETING_ALREADY_FINISHED);
        }
        if (meeting.getStatus() == MeetingStatus.CREATED) {
            throw new CustomException(ErrorCode.MEETING_NOT_STARTED);
        }
        meeting.end();
        return MeetingResponse.from(meeting);
    }

    /**
     * 회의 내 이슈 현황 요약을 반환한다. (Issue 연동 전 임시)
     */
    @Override
    public MeetingStatusResponse getStatus(Long meetingId) {
        // TODO: IssueRepository 연동 후 구현
        return MeetingStatusResponse.builder()
                .openIssues(0).inReviewIssues(0).closedIssues(0)
                .build();
    }

    /**
     * 회의 참여자 목록을 조회한다.
     */
    @Override
    public List<MeetingMemberResponse> getMembers(Long meetingId) {
        return meetingMemberRepository.findByMeetingId(meetingId).stream()
                .map(m -> MeetingMemberResponse.builder()
                        .userId(m.getUserId())
                        .displayName("User" + m.getUserId())
                        .role(m.getRole().name())
                        .status("ONLINE")
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * 회의와 사용자 권한을 조회하고 Owner 여부를 확인한다.
     */
    private Meeting getMeetingWithOwnerCheck(Long meetingId, Long userId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_FOUND));
        if (meeting.getOwner() != null) {
            if (!meeting.getOwner().equals(userId)) {
                throw new CustomException(ErrorCode.MEETING_NOT_OWNER);
            }
            return meeting;
        }

        MeetingMember member = meetingMemberRepository.findByMeetingIdAndUserId(meetingId, userId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_MEMBER));
        if (!member.isOwner()) {
            throw new CustomException(ErrorCode.MEETING_NOT_OWNER);
        }
        return meeting;
    }
}
