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
    AUTH_EMAIL_DUPLICATED("AUTH-409-1", HttpStatus.CONFLICT, "이미 가입된 이메일입니다."),
    AUTH_INVALID_CODE("AUTH-400-1", HttpStatus.BAD_REQUEST, "잘못된 인증 코드입니다."),
    AUTH_CODE_EXPIRED("AUTH-400-2", HttpStatus.BAD_REQUEST, "인증 코드가 만료되었습니다."),
    AUTH_EMAIL_NOT_VERIFIED("AUTH-400-3", HttpStatus.BAD_REQUEST, "이메일 인증이 완료되지 않았습니다."),
    AUTH_EMAIL_SEND_FAILED("AUTH-500-1", HttpStatus.INTERNAL_SERVER_ERROR, "이메일 발송에 실패했습니다."),
    AUTH_SEND_LIMIT_EXCEEDED("AUTH-429-1", HttpStatus.TOO_MANY_REQUESTS, "이메일 발송 횟수를 초과했습니다. 1시간 후 다시 시도해주세요.");

    //USER

    //ISSUE
    ISSUE_RECORD_NOT_FOUND("ISSUE-404-1",HttpStatus.NOT_FOUND,"해당 결정문을 찾을 수 없습니다.");
    //필요한거 추가해서 쓰기



    private final String code; //에러코드
    private final HttpStatus httpStatus; //http상태코드
    private final String msg; //에러메세지
}
