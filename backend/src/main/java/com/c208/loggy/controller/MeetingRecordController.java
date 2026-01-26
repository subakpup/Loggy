package com.c208.loggy.controller;

import com.c208.loggy.dto.ApiResponseDto;
import com.c208.loggy.dto.request.MeetingRecordRequest;
import com.c208.loggy.dto.response.MeetingRecordDraftResponse;
import com.c208.loggy.entity.MeetingRecords;
import com.c208.loggy.service.MeetingRecordService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Slf4j
@RequiredArgsConstructor
@RequestMapping("/api/v1/meeting-records")
public class MeetingRecordController {

    private final MeetingRecordService meetingRecordService;

    @Operation(
            summary = "회의록 초안 조회 api",
            description = "meeting id로 회의록 초안을 불러옵니다"
            //TODO:나중에 인증필요하다고 명시 필요
    )
    @GetMapping("/{meetingId}/draft")
    public ResponseEntity<ApiResponseDto<?>> getDraft(@PathVariable Long meetingId){

        MeetingRecordDraftResponse data = meetingRecordService.getDraft(meetingId);
        return ResponseEntity.ok(ApiResponseDto.success(data));
    }

    @Operation(
            summary = "회의록 조회 api",
            description = "meeting id로 생성된 회의록을 조회합니다"
            //TODO:나중에 인증필요하다고 명시 필요
    )
    @GetMapping("/{meetingId}")
    public ResponseEntity<ApiResponseDto<?>> getMeetingRecord(@PathVariable Long meetingId){

        MeetingRecords data = meetingRecordService.getMeetingRecords(meetingId);
        return ResponseEntity.ok(ApiResponseDto.success(data));
    }

    @Operation(
            summary = "회의록 생성 api",
            description = "편집된 회의록을 저장합니다."
            //TODO:나중에 인증필요하다고 명시 필요
    )
    @PostMapping("/{meetingId}/save")
    public ResponseEntity<ApiResponseDto<?>> saveMeetingRecord(@PathVariable Long meetingId, @RequestBody MeetingRecordRequest meetingRecordRequest){
        MeetingRecords data = meetingRecordService.saveMeetingRecords(meetingId,meetingRecordRequest);
        return ResponseEntity.ok(ApiResponseDto.success(data));
    }



}
