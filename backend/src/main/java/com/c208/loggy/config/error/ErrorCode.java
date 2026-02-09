package com.c208.loggy.config.error;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum ErrorCode {

    //COMMON
    COMMON_INTERNAL_ERROR("COMMON-500-1", HttpStatus.INTERNAL_SERVER_ERROR, "예상치 못한 서버 오류가 발생하였습니다."),
    COMMON_INVALID_INPUT("COMMON-400-1", HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),

    //AUTH
    AUTH_EMAIL_DUPLICATED("AUTH-409-1", HttpStatus.CONFLICT, "이미 가입된 이메일입니다."),
    AUTH_INVALID_CODE("AUTH-400-1", HttpStatus.BAD_REQUEST, "잘못된 인증 코드입니다."),
    AUTH_CODE_EXPIRED("AUTH-400-2", HttpStatus.BAD_REQUEST, "인증 코드가 만료되었습니다."),
    AUTH_EMAIL_NOT_VERIFIED("AUTH-400-3", HttpStatus.BAD_REQUEST, "이메일 인증이 완료되지 않았습니다."),
    AUTH_EMAIL_SEND_FAILED("AUTH-500-1", HttpStatus.INTERNAL_SERVER_ERROR, "이메일 발송에 실패했습니다."),
    AUTH_SEND_LIMIT_EXCEEDED("AUTH-429-1", HttpStatus.TOO_MANY_REQUESTS, "이메일 발송 횟수를 초과했습니다. 1시간 후 다시 시도해주세요."),
    AUTH_LOGIN_FAILED("AUTH-401-1", HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),  // 로그인 실패 (이메일 미존재 or 비밀번호 불일치)
    AUTH_TOKEN_EXPIRED("AUTH-401-2", HttpStatus.UNAUTHORIZED, "토큰이 만료되었습니다."),                  // JWT 만료 시
    AUTH_TOKEN_INVALID("AUTH-401-3", HttpStatus.UNAUTHORIZED, "유효하지 않은 토큰입니다."),               // JWT 위변조 시

    AUTH_UNAUTHORIZED("AUTH-401-4", HttpStatus.UNAUTHORIZED, "인증이 필요합니다."),

    AUTH_SOCIAL_TOKEN_INVALID("AUTH-401-5", HttpStatus.UNAUTHORIZED, "소셜 로그인 토큰 검증에 실패했습니다."),
    AUTH_SOCIAL_ONLY_ACCOUNT("AUTH-400-4", HttpStatus.BAD_REQUEST, "소셜 로그인 전용 계정입니다. 소셜 로그인을 이용해주세요."),
    AUTH_REFRESH_TOKEN_NOT_FOUND("AUTH-401-6", HttpStatus.UNAUTHORIZED, "리프레시 토큰을 찾을 수 없습니다."),
    AUTH_REFRESH_TOKEN_MISMATCH("AUTH-401-7", HttpStatus.UNAUTHORIZED, "리프레시 토큰이 일치하지 않습니다."),
    AUTH_PASSWORD_RESET_TOKEN_INVALID("AUTH-400-6", HttpStatus.BAD_REQUEST, "비밀번호 재설정 토큰이 유효하지 않거나 만료되었습니다."),
    AUTH_PASSWORD_RESET_USER_NOT_FOUND("AUTH-404-2", HttpStatus.NOT_FOUND, "해당 이메일로 가입된 계정이 없습니다."),
    AUTH_PASSWORD_INCORRECT("AUTH-400-7", HttpStatus.BAD_REQUEST, "현재 비밀번호가 올바르지 않습니다."),

    //USER — 사용자 프로필/상태 관련 (AUTH_USER_NOT_FOUND를 흡수하여 통일)
    USER_NOT_FOUND("USER-404-1", HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    //MEETING
    MEETING_NOT_FOUND("MEETING-404-1", HttpStatus.NOT_FOUND, "회의를 찾을 수 없습니다."),
    MEETING_NOT_MEMBER("MEETING-403-1", HttpStatus.FORBIDDEN, "회의 참여자가 아닙니다."),
    MEETING_NOT_OWNER("MEETING-403-2", HttpStatus.FORBIDDEN, "회의 소유자만 수행할 수 있습니다."),
    MEETING_ALREADY_STARTED("MEETING-400-1", HttpStatus.BAD_REQUEST, "이미 시작된 회의입니다."),
    MEETING_ALREADY_FINISHED("MEETING-400-2", HttpStatus.BAD_REQUEST, "이미 종료된 회의입니다."),
    MEETING_NOT_STARTED("MEETING-400-3", HttpStatus.BAD_REQUEST, "아직 시작되지 않은 회의입니다."),
    MEETING_NOT_FINISHED("MEETING-400-4",HttpStatus.BAD_REQUEST,"아직 종료되지 않은 회의입니다."),


    //필요한거 추가해서 쓰기

    //CHAT
    INVALID_CHAT_SCOPE("CHAT-400-1", HttpStatus.BAD_REQUEST, "MEETING 스코프에서는 커밋할 수 없습니다."),
    ANSWER_REQUIRES_REF("CHAT-400-2", HttpStatus.BAD_REQUEST, "ANSWER는 refChatId가 필요합니다."),
    INVALID_REF_CHAT("CHAT-400-3", HttpStatus.BAD_REQUEST, "답글은 QUESTION 타입에만 가능합니다."),
    INVALID_ANSWER_TARGET("CHAT-400-4", HttpStatus.BAD_REQUEST, "ANSWER는 QUESTION에만 답글할 수 있습니다."),
    CROSS_SCOPE_REF_NOT_ALLOWED("CHAT-400-6", HttpStatus.BAD_REQUEST, "다른 채팅방의 메시지를 참조할 수 없습니다."),
    NOT_MEETING_MEMBER("CHAT-403-1", HttpStatus.FORBIDDEN, "해당 회의의 참여자가 아닙니다."),
    REF_CHAT_NOT_FOUND("CHAT-404-1", HttpStatus.NOT_FOUND, "참조하는 채팅을 찾을 수 없습니다."),

    //ISSUE
    ISSUE_RECORD_NOT_FOUND("ISSUE-404-1",HttpStatus.NOT_FOUND,"해당 결정문을 찾을 수 없습니다."),


    //MEETINGRECORD
    MEETINGRECORD_NOT_FOUND("MEETINGRECORD-404-1", HttpStatus.NOT_FOUND,"해당 회의록을 찾을 수 없습니다."),
    MEETINGRECORD_DUPLICATED("MEETINGRECORD-409-1", HttpStatus.CONFLICT,"해당 회의록을 찾을 수 없습니다."),

    ISSUE_NOT_FOUND("ISSUE-404-2", HttpStatus.NOT_FOUND, "안건을 찾을 수 없습니다."),
    ISSUE_PARENT_NOT_FOUND("ISSUE-404-3", HttpStatus.NOT_FOUND, "상위 안건을 찾을 수 없습니다."),
    ISSUE_NOT_MAINTAINER("ISSUE-403-1", HttpStatus.FORBIDDEN, "안건의 결정권자만 수행할 수 있습니다."),
    ISSUE_NOT_CLOSED("ISSUE-400-1", HttpStatus.BAD_REQUEST, "종료되지 않은 안건은 재오픈할 수 없습니다."),

    //BRANCH
    BRANCH_NOT_FOUND("BRANCH-404-1", HttpStatus.NOT_FOUND, "브랜치를 찾을 수 없습니다."),
    BRANCH_NAME_DUPLICATE("BRANCH-400-1", HttpStatus.BAD_REQUEST, "동일한 이름의 브랜치가 이미 존재합니다."),
    BRANCH_ALREADY_CLOSED("BRANCH-400-2", HttpStatus.BAD_REQUEST, "이미 종료된 브랜치입니다."),

    //NOTIFICATION
    NOTIFICATION_NOT_FOUND("NOTI-404-1", HttpStatus.NOT_FOUND, "알림을 찾을 수 없습니다."),
    NOTIFICATION_ACCESS_DENIED("NOTI-403-1", HttpStatus.FORBIDDEN, "해당 알림에 접근 권한이 없습니다."),

    //TEAM
    TEAM_NOT_FOUND("TEAM-404-1", HttpStatus.NOT_FOUND, "팀을 찾을 수 없습니다."),
    TEAM_NOT_MEMBER("TEAM-403-1", HttpStatus.FORBIDDEN, "팀 멤버가 아닙니다."),
    TEAM_NOT_LEADER("TEAM-403-2", HttpStatus.FORBIDDEN, "팀 리더만 수행할 수 있습니다."),
    TEAM_ALREADY_MEMBER("TEAM-409-1", HttpStatus.CONFLICT, "이미 팀 멤버입니다."),
    TEAM_LEADER_CANNOT_LEAVE("TEAM-400-1", HttpStatus.BAD_REQUEST, "팀 리더는 탈퇴할 수 없습니다. 리더를 위임하세요."),
    TEAM_CANNOT_REMOVE_SELF("TEAM-400-2", HttpStatus.BAD_REQUEST, "자기 자신은 추방할 수 없습니다."),
    TEAM_NOT_MEMBER_BY_MEETINGID("TEAM-403-3",HttpStatus.FORBIDDEN,"회의가 속한 팀의 멤버가 아닙니다."),
    //INVITE
    INVITE_NOT_FOUND("INVITE-404-1", HttpStatus.NOT_FOUND, "초대를 찾을 수 없습니다."),
    INVITE_ALREADY_EXISTS("INVITE-409-1", HttpStatus.CONFLICT, "이미 초대가 존재합니다."),
    INVITE_NOT_TARGET_USER("INVITE-403-1", HttpStatus.FORBIDDEN, "초대 대상자가 아닙니다."),
    INVITE_ALREADY_RESPONDED("INVITE-400-1", HttpStatus.BAD_REQUEST, "이미 응답한 초대입니다."),
    INVITE_EXPIRED("INVITE-400-2", HttpStatus.BAD_REQUEST, "만료된 초대입니다."),
    INVITE_NOT_INVITER("INVITE-403-2", HttpStatus.FORBIDDEN, "초대자만 취소할 수 있습니다."),

    //FRIEND
    FRIEND_REQUEST_NOT_FOUND("FRIEND-404-1", HttpStatus.NOT_FOUND, "친구 요청을 찾을 수 없습니다."),
    FRIEND_REQUEST_ALREADY_EXISTS("FRIEND-409-1", HttpStatus.CONFLICT, "이미 친구 요청을 보냈습니다."),
    FRIEND_ALREADY_EXISTS("FRIEND-409-2", HttpStatus.CONFLICT, "이미 친구입니다."),
    FRIEND_REQUEST_TO_SELF("FRIEND-400-1", HttpStatus.BAD_REQUEST, "자기 자신에게 친구 요청을 보낼 수 없습니다."),
    FRIEND_REQUEST_NOT_RECEIVER("FRIEND-403-1", HttpStatus.FORBIDDEN, "친구 요청의 수신자가 아닙니다."),
    FRIEND_REQUEST_NOT_SENDER("FRIEND-403-2", HttpStatus.FORBIDDEN, "친구 요청의 발신자가 아닙니다."),
    FRIEND_NOT_FOUND("FRIEND-404-2", HttpStatus.NOT_FOUND, "친구 관계를 찾을 수 없습니다."),

    //DM
    DM_SESSION_NOT_FOUND("DM-404-1", HttpStatus.NOT_FOUND, "DM 세션을 찾을 수 없습니다."),
    DM_SESSION_ACCESS_DENIED("DM-403-1", HttpStatus.FORBIDDEN, "해당 DM 세션에 접근 권한이 없습니다."),
    DM_SELF_MESSAGE("DM-400-1", HttpStatus.BAD_REQUEST, "자기 자신에게 DM을 보낼 수 없습니다."),

    //PROPOSAL (PR)
    PROPOSAL_NOT_FOUND("PR-404-1", HttpStatus.NOT_FOUND, "PR을 찾을 수 없습니다."),
    PROPOSAL_INVALID_BRANCH("PR-400-1", HttpStatus.BAD_REQUEST, "유효하지 않은 브랜치가 포함되어 있습니다."),

    //WHITEBOARD
    WHITEBOARD_NOT_FOUND("BOARD-404-1", HttpStatus.NOT_FOUND, "화이트보드를 찾을 수 없습니다."),
    WHITEBOARD_ALREADY_EXISTS("BOARD-409-1", HttpStatus.CONFLICT, "이미 활성화된 화이트보드가 있습니다."),
    WHITEBOARD_ACCESS_DENIED("BOARD-403-1", HttpStatus.FORBIDDEN, "화이트보드 접근 권한이 없습니다.");

    private final String code; //에러코드
    private final HttpStatus httpStatus; //http상태코드
    private final String msg; //에러메세지
}
