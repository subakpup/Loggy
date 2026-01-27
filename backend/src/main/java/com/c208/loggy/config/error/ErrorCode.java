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
    INVALID_CHAT_SCOPE("CHAT-400-1", HttpStatus.BAD_REQUEST, "MEETING 스코프에서는 커밋할 수 없습니다."),
    ANSWER_REQUIRES_REF("CHAT-400-2", HttpStatus.BAD_REQUEST, "ANSWER는 refChatId가 필요합니다."),
    INVALID_REF_CHAT("CHAT-400-3", HttpStatus.BAD_REQUEST, "답글은 QUESTION 타입에만 가능합니다."),
    INVALID_ANSWER_TARGET("CHAT-400-4", HttpStatus.BAD_REQUEST, "ANSWER는 QUESTION에만 답글할 수 있습니다."),
    MEETING_NOT_STARTED("CHAT-400-5", HttpStatus.BAD_REQUEST, "아직 시작되지 않은 회의입니다."),
    CROSS_SCOPE_REF_NOT_ALLOWED("CHAT-400-6", HttpStatus.BAD_REQUEST, "다른 채팅방의 메시지를 참조할 수 없습니다."),
    NOT_MEETING_MEMBER("CHAT-403-1", HttpStatus.FORBIDDEN, "해당 회의의 참여자가 아닙니다."),
    REF_CHAT_NOT_FOUND("CHAT-404-1", HttpStatus.NOT_FOUND, "참조하는 채팅을 찾을 수 없습니다."),
    MEETING_NOT_FOUND("CHAT-404-2", HttpStatus.NOT_FOUND, "존재하지 않는 회의입니다."),
    ISSUE_NOT_FOUND("CHAT-404-3", HttpStatus.NOT_FOUND, "존재하지 않는 안건입니다."),
    BRANCH_NOT_FOUND("CHAT-404-4", HttpStatus.NOT_FOUND, "존재하지 않는 브랜치입니다.");

    //필요한거 추가해서 쓰기


    private final String code; //에러코드
    private final HttpStatus httpStatus; //http상태코드
    private final String msg; //에러메세지
}
