import { client } from './client';

// ========== Types ==========

export interface FriendDto {
    userId: number;
    displayName: string;
    email: string;
    status: string; // ONLINE | OFFLINE | MEETING | EMPTY
}

export interface FriendRequestDto {
    id: number;
    senderId: number;
    senderDisplayName: string;
    senderEmail: string;
    receiverId: number;
    receiverDisplayName: string;
    receiverEmail: string;
    status: string; // PENDING | ACCEPTED | REJECTED | CANCELLED
    createdAt: string;
}

// ========== API Functions ==========

// 친구 목록 조회
export const getFriends = async (): Promise<FriendDto[]> => {
    const response = await client.get('/friends') as any;
    return response.data.friends;
};

// 친구 요청 전송
export const sendFriendRequest = async (targetUserId: number): Promise<FriendRequestDto> => {
    const response = await client.post('/friends/requests', { targetUserId }) as any;
    return response.data;
};

// 친구 요청 응답 (수락/거절)
export const respondFriendRequest = async (senderId: number, accept: boolean): Promise<void> => {
    await client.put(`/friends/requests/${senderId}`, { accept });
};

// 보낸 친구 요청 취소
export const cancelFriendRequest = async (receiverId: number): Promise<void> => {
    await client.delete(`/friends/requests/${receiverId}`);
};

// 받은 친구 요청 목록
export const getReceivedRequests = async (): Promise<FriendRequestDto[]> => {
    const response = await client.get('/friends/requests/received') as any;
    return response.data.requests;
};

// 보낸 친구 요청 목록
export const getSentRequests = async (): Promise<FriendRequestDto[]> => {
    const response = await client.get('/friends/requests/sent') as any;
    return response.data.requests;
};

// 친구 삭제
export const deleteFriend = async (friendId: number): Promise<void> => {
    await client.delete(`/friends/${friendId}`);
};
