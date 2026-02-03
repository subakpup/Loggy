import { client } from './client';

export interface UserProfile {
    id: number;
    email: string;
    displayName: string;
    status: string;
}

// 내 정보 조회
export const getMyProfile = async (): Promise<UserProfile> => {
    const response = await client.get('/users/me') as any;
    return response.data;
};

// 특정 사용자 정보 조회
export const getUserProfile = async (userId: number): Promise<UserProfile> => {
    const response = await client.get(`/users/${userId}`) as any;
    return response.data;
};

// 내 정보 수정
export const updateMyProfile = async (data: { displayName?: string }) => {
    const response = await client.put('/users/me', data) as any;
    return response.data;
};

// 상태 변경
export const updateMyStatus = async (status: string) => {
    const response = await client.put('/users/me/status', { status }) as any;
    return response.data;
};

// ========== User Search ==========

export interface UserSearchResult {
    id: number;
    email: string;
    displayName: string;
}

// CursorResponse is now in types/api.ts
import type { CursorResponse } from '../types/api';

// 사용자 검색 (이메일 또는 닉네임) - renamed to avoid conflict with team.ts searchUsers
export const searchAllUsers = async (
    query: string,
    lastId: number = 0,
    size: number = 20
): Promise<CursorResponse<UserSearchResult>> => {
    const response = await client.get('/users/search', {
        params: { q: query, lastId, size }
    }) as any;
    return response.data;
};
