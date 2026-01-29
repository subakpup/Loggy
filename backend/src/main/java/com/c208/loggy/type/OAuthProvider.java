package com.c208.loggy.type;

/**
 * 지원하는 OAuth 제공자 목록
 * - AuthIdentity.provider 필드에 사용
 * - 클라이언트에서 전달하는 provider 문자열을 valueOf()로 변환
 */
public enum OAuthProvider {
    GOOGLE,
    NAVER
}
