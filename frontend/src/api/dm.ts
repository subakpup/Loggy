import { client } from './client';

// ============ Types ============

export interface DmSessionDto {
    sessionId: number;
    otherUserId: number;
    otherUserName: string;
    lastMessage: string | null;
    lastMessageAt: string | null;
    unreadCount: number;
}

export interface DmMessageDto {
    id: number;
    sessionId: number;  // WebSocket에서 메시지 필터링용
    senderId: number;
    content: string;
    seq: number;
    sendAt: string;
    isRead: boolean;
}

export interface DmCreateRequest {
    targetUserId: number;
}

// ============ API Functions ============

/**
 * DM 세션 생성 또는 기존 세션 조회
 */
export const createOrGetDmSession = async (targetUserId: number): Promise<{ sessionId: number }> => {
    const response: any = await client.post('/dm', { targetUserId });
    return response.data;
};

/**
 * 내 DM 세션 목록 조회
 */
export const getDmSessions = async (): Promise<DmSessionDto[]> => {
    const response: any = await client.get('/dm');
    return response.data.sessions;
};

/**
 * DM 메시지 조회 (커서 기반 페이징)
 */
export const getDmMessages = async (
    sessionId: number,
    lastSeq: number = 0,
    limit: number = 50,
    beforeSeq?: number
): Promise<DmMessageDto[]> => {
    const response: any = await client.get(`/dm/${sessionId}/messages`, {
        params: { lastSeq, limit, beforeSeq }
    });
    return response.data.messages;
};

/**
 * DM 읽음 처리
 */
export const markDmAsRead = async (sessionId: number): Promise<void> => {
    await client.put(`/dm/${sessionId}/read`);
};

/**
 * DM 세션 나가기
 */
export const leaveDmSession = async (sessionId: number): Promise<void> => {
    await client.delete(`/dm/${sessionId}`);
};
