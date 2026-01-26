package com.c208.loggy.config.error;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum ErrorCode {

    //COMMON
    COMMON_INTERNAL_ERROR("COMMON-500-1", HttpStatus.INTERNAL_SERVER_ERROR, "예상치 못한 서버 오류가 발생하였습니다."),

    //AUTH

    //USER

    //MEETING
    MEETING_NOT_FOUND("MEETING-404-1", HttpStatus.NOT_FOUND, "회의를 찾을 수 없습니다."),
    MEETING_NOT_MEMBER("MEETING-403-1", HttpStatus.FORBIDDEN, "회의 참여자가 아닙니다."),
    MEETING_NOT_OWNER("MEETING-403-2", HttpStatus.FORBIDDEN, "회의 소유자만 수행할 수 있습니다."),
    MEETING_ALREADY_STARTED("MEETING-400-1", HttpStatus.BAD_REQUEST, "이미 시작된 회의입니다."),
    MEETING_ALREADY_FINISHED("MEETING-400-2", HttpStatus.BAD_REQUEST, "이미 종료된 회의입니다."),
    MEETING_NOT_STARTED("MEETING-400-3", HttpStatus.BAD_REQUEST, "아직 시작되지 않은 회의입니다.");

    //필요한거 추가해서 쓰기


    private final String code; //에러코드
    private final HttpStatus httpStatus; //http상태코드
    private final String msg; //에러메세지
}
