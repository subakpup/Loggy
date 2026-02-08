import { client } from './client';

export type ChatScopeType = 'MEETING' | 'ISSUE' | 'BRANCH';

import type { ApiResponse } from '../types/api';

export interface ChatMessageDto {
    id?: number;
    seq?: number;
    scopeType: ChatScopeType;
    scopeId: number;
    userId: number;
    userName?: string;
    content: string;
    sendAt?: string;
    chatType?: 'INFO' | 'OPINION' | 'QUESTION' | 'ANSWER' | 'TODO' | 'SYSTEM' | null;
    refChatId?: number | null;
}

/**
 * 채팅 내역 조회 (무한 스크롤)
 * @param scopeType MEETING | ISSUE
 * @param scopeId 회의 또는 이슈 ID
 * @param lastSeq 이전 로드한 마지막 시퀀스 (0이면 최신부터)
 * @param limit 가져올 메시지 수 (0이면 전체)
 */
export const getChatHistory = async (
    scopeType: ChatScopeType,
    scopeId: number,
    lastSeq: number = 0,
    limit: number = 20,
    beforeSeq?: number
): Promise<ChatMessageDto[]> => {
    const response = await client.get<ApiResponse<ChatMessageDto[]>>(
        `/chats`,
        { params: { scopeType, scopeId, lastSeq, limit, beforeSeq } }
    ) as unknown as ApiResponse<ChatMessageDto[]>;
    return response.data;
};
