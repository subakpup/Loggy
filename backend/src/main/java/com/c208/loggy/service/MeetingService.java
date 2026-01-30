package com.c208.loggy.service;

import com.c208.loggy.dto.request.MeetingCreateRequest;
import com.c208.loggy.dto.response.*;

import java.util.List;

public interface MeetingService {
    MeetingResponse create(Long teamId, Long userId, MeetingCreateRequest request);
    List<MeetingListResponse> findByTeamId(Long teamId, Long userId);
    MeetingDetailResponse findById(Long meetingId, Long userId);
    void join(Long meetingId, Long userId);
    void start(Long meetingId, Long userId);
    MeetingResponse end(Long meetingId, Long userId);
    MeetingStatusResponse getStatus(Long meetingId, Long userId);
    List<MeetingMemberResponse> getMembers(Long meetingId, Long userId);
}
