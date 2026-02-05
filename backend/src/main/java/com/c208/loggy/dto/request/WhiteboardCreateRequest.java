package com.c208.loggy.dto.request;

import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 화이트보드 세션 생성 요청
 */
@Getter
@NoArgsConstructor
public class WhiteboardCreateRequest {
    // 현재 추가 파라미터 없음 (브랜치당 1개 화이트보드)
    // 향후 확장 가능 (예: 배경색, 캔버스 크기 등)
}
