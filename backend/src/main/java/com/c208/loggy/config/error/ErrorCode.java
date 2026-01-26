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

    //CHAT
    INVALID_CHAT_SCOPE("C001", HttpStatus.BAD_REQUEST, "MEETING 스코프에서는 커밋할 수 없습니다");

    //필요한거 추가해서 쓰기


    private final String code; //에러코드
    private final HttpStatus httpStatus; //http상태코드
    private final String msg; //에러메세지
}
