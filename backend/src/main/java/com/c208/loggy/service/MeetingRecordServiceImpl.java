package com.c208.loggy.service;

import com.c208.loggy.config.error.ErrorCode;
import com.c208.loggy.config.error.exception.CustomException;
import com.c208.loggy.dto.request.MeetingRecordRequest;
import com.c208.loggy.dto.response.MeetingRecordDraftResponse;
import com.c208.loggy.entity.MeetingRecords;
import com.c208.loggy.repository.MeetingRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeetingRecordServiceImpl implements MeetingRecordService{

    private final MeetingRecordRepository meetingRecordRepository;

    @Override
    public MeetingRecordDraftResponse getDraft(Long meetingId) {
        //TODO:meetingId가 유효한지 확인

        //content 조립

        return null;
    }

    @Override
    public MeetingRecords getMeetingRecords(Long meetingId) {
        //TODO:meetingId가 유효한지 확인
        return meetingRecordRepository.findByMeetingId(meetingId).orElseThrow(()->new CustomException(ErrorCode.MEETINGRECORD_NOT_FOUND));
    }

    @Transactional
    @Override
    public MeetingRecords saveMeetingRecords(Long meetingId, MeetingRecordRequest meetingRecordRequest) {

        //TODO:meetingId가 유효한지 확인

        //회의록 entity 생성
        MeetingRecords meetingRecords = new MeetingRecords(
                meetingId,
                meetingRecordRequest.getContent()
        );
        //MeetingRecord 저장
        try{
            meetingRecordRepository.save(meetingRecords);
        } catch(DataIntegrityViolationException e){
            throw new CustomException(ErrorCode.MEETINGRECORD_DUPLICATED);
        }
        return meetingRecords;
    }
}
