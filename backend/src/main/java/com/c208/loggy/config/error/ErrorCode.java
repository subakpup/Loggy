package com.c208.loggy.config.error;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum ErrorCode {

    //COMMON
    COMMON_INTERNAL_ERROR("COMMON-500-1",HttpStatus.INTERNAL_SERVER_ERROR,"예상치 못한 서버 오류가 발생하였습니다."),
    //AUTH

    //USER

    //ISSUE
    ISSUE_RECORD_NOT_FOUND("ISSUE-404-1",HttpStatus.NOT_FOUND,"해당 결정문을 찾을 수 없습니다."),

    //MEETINGRECORD
    MEETINGRECORD_NOT_FOUND("MEETINGRECORD-404-1", HttpStatus.NOT_FOUND,"해당 회의록을 찾을 수 없습니다."),
    MEETINGRECORD_DUPLICATED("MEETINGRECORD-409-1", HttpStatus.CONFLICT,"해당 회의록을 찾을 수 없습니다.");

    //필요한거 추가해서 쓰기



    private final String code; //에러코드
    private final HttpStatus httpStatus; //http상태코드
    private final String msg; //에러메세지
}
