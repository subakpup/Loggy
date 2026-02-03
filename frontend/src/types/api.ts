// 공통 API 응답 타입
export interface ApiResponse<T> {
    success: boolean;
    data: T;
    msg: string;
    errorCode?: string;
}

// 커서 기반 페이지네이션 응답
export interface CursorResponse<T> {
    content: T[];
    hasNext: boolean;
    nextCursor?: number;
}

// 공통 에러 타입
export interface ApiError {
    success: false;
    msg: string;
    errorCode: string;
}
