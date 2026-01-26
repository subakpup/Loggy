package com.c208.loggy.service.meeting;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.entity.meeting.*;
import com.c208.loggy.repository.meeting.*;
import com.c208.loggy.type.meeting.*;
import com.c208.loggy.dto.meeting.request.MeetingCreateRequest;
import com.c208.loggy.dto.meeting.response.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final MeetingMemberRepository meetingMemberRepository;

    @Transactional
    public MeetingResponse create(Long teamId, Long userId, MeetingCreateRequest request) {
        Meeting meeting = Meeting.builder()
                .teamId(teamId)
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

    public List<MeetingListResponse> findByTeamId(Long teamId) {
        return meetingRepository.findByTeamIdOrderByCreatedAtDesc(teamId).stream()
                .map(m -> MeetingListResponse.from(m, meetingMemberRepository.countByMeetingId(m.getId())))
                .collect(Collectors.toList());
    }

    public MeetingDetailResponse findById(Long meetingId) {
        Meeting meeting = meetingRepository.findByIdWithMembers(meetingId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_FOUND));

        List<MeetingMemberResponse> memberResponses = meeting.getMembers().stream()
                .map(m -> MeetingMemberResponse.builder()
                        .userId(m.getUserId())
                        .displayName("User" + m.getUserId()) // TODO: UserService 연동
                        .role(m.getRole().name().toLowerCase())
                        .status("online")
                        .build())
                .collect(Collectors.toList());

        return MeetingDetailResponse.builder()
                .id(meeting.getId())
                .name(meeting.getName())
                .status(meeting.getStatus().name().toLowerCase())
                .createdAt(meeting.getCreatedAt())
                .startedAt(meeting.getStartedAt())
                .finishedAt(meeting.getFinishedAt())
                .members(memberResponses)
                .build();
    }

    public void join(Long meetingId, Long userId) {
        if (!meetingMemberRepository.existsByMeetingIdAndUserId(meetingId, userId)) {
            throw new CustomException(ErrorCode.MEETING_NOT_MEMBER);
        }
    }

    @Transactional
    public void start(Long meetingId, Long userId) {
        Meeting meeting = getMeetingWithOwnerCheck(meetingId, userId);
        if (meeting.getStatus() != MeetingStatus.CREATED) {
            throw new CustomException(ErrorCode.MEETING_ALREADY_STARTED);
        }
        meeting.start();
    }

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

    public MeetingStatusResponse getStatus(Long meetingId) {
        // TODO: IssueRepository 연동 후 구현
        return MeetingStatusResponse.builder()
                .openIssues(0).inReviewIssues(0).closedIssues(0)
                .build();
    }

    public List<MeetingMemberResponse> getMembers(Long meetingId) {
        return meetingMemberRepository.findByMeetingId(meetingId).stream()
                .map(m -> MeetingMemberResponse.builder()
                        .userId(m.getUserId())
                        .displayName("User" + m.getUserId())
                        .role(m.getRole().name().toLowerCase())
                        .status("online")
                        .build())
                .collect(Collectors.toList());
    }

    private Meeting getMeetingWithOwnerCheck(Long meetingId, Long userId) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_FOUND));
        MeetingMember member = meetingMemberRepository.findByMeetingIdAndUserId(meetingId, userId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEETING_NOT_MEMBER));
        if (!member.isOwner()) {
            throw new CustomException(ErrorCode.MEETING_NOT_OWNER);
        }
        return meeting;
    }
}
