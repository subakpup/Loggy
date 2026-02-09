package com.c208.loggy.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * 커서 기반 페이징 공통 응답 DTO
 * - content: 조회 결과 리스트
 * - hasNext: 다음 페이지 존재 여부
 */
@Getter
@Builder
public class CursorResponse<T> {

    private List<T> content;
    private boolean hasNext;

    public static <T> CursorResponse<T> of(List<T> content, boolean hasNext) {
        return CursorResponse.<T>builder()
                .content(content)
                .hasNext(hasNext)
                .build();
    }
}
