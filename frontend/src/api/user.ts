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
