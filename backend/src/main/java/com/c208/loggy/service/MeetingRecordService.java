package com.c208.loggy.service;

import com.c208.loggy.dto.request.MeetingRecordRequest;
import com.c208.loggy.dto.response.MeetingRecordDraftResponse;
import com.c208.loggy.entity.MeetingRecords;

public interface MeetingRecordService {

    //회의록 초안 조회
    public MeetingRecordDraftResponse getDraft(Long meetingId,Long userId);
    //회의록 조회
    public MeetingRecords getMeetingRecords(Long meetingId,Long userId);
    //회의록 생성
    public MeetingRecords saveMeetingRecords(Long meetingId, MeetingRecordRequest meetingRecordRequest,Long userId);
}
