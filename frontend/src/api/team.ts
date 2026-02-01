import { client } from './client';

interface ApiResponse<T> {
    success: boolean;
    data: T;
    msg: string;
    errorCode?: string;
}

export interface TeamCreateRequest {
    name: string;
}

// 팀 생성 API 응답 (TeamResponse)
export interface TeamCreateResponse {
    id: number;
    name: string;
    createdAt: string;
}

export interface TeamListResponse {
    id: number;
    name: string;
    memberCount: number;
    myRole: string;
    createdAt: string;
}

export interface TeamMemberResponse {
    userId: number;
    displayName: string;
    email: string;
    role: string;
    joinedAt: string;
}

export interface TeamDetailResponse {
    id: number;
    name: string;
    leaderId: number;
    createdAt: string;
    members: TeamMemberResponse[];
}

export interface UserSearchResponse {
    id: number;
    email: string;
    displayName: string;
}

export interface TeamInviteResponse {
    id: number;
    teamId: number;
    teamName: string;
    inviterUserId: number;
    inviterName: string;
    targetUserId: number;
    targetUserName: string;
    status: string;
    createdAt: string;
    expiresAt: string;
}

// 팀 생성
export const createTeam = async (data: TeamCreateRequest): Promise<TeamCreateResponse> => {
    const response = await client.post<ApiResponse<TeamCreateResponse>>('/teams', data) as unknown as ApiResponse<TeamCreateResponse>;
    return response.data;
};

// 내 팀 목록 조회
export const getMyTeams = async (): Promise<TeamListResponse[]> => {
    const response = await client.get('/teams') as any;
    // API returns { success, data: { teams: [...] } }
    if (response?.data?.teams && Array.isArray(response.data.teams)) {
        return response.data.teams;
    }
    // Fallback: data is directly array
    if (response?.data && Array.isArray(response.data)) {
        return response.data;
    }
    if (Array.isArray(response)) {
        return response;
    }
    console.warn("Unexpected response format for getMyTeams:", response);
    return [];
};

// 팀 상세 조회
export const getTeamDetail = async (teamId: number): Promise<TeamDetailResponse> => {
    const response = await client.get(`/teams/${teamId}`) as any;
    if (response?.data) return response.data;
    // Fallback if structure matches directly (unlikely for detail but good practice/or if using any)
    return response as TeamDetailResponse;
};

// 팀 삭제
export const deleteTeam = async (teamId: number) => {
    await client.delete<ApiResponse<void>>(`/teams/${teamId}`);
};

// 팀 정보 수정
export const updateTeam = async (teamId: number, name: string) => {
    const response = await client.put<ApiResponse<TeamListResponse>>(`/teams/${teamId}`, { name }) as unknown as ApiResponse<TeamListResponse>;
    return response.data;
};

// 팀 나가기
export const leaveTeam = async (teamId: number) => {
    await client.delete<ApiResponse<void>>(`/teams/${teamId}/members/me`);
};

// 팀원 초대
export const inviteMember = async (teamId: number, targetUserId: number) => {
    const response = await client.post<ApiResponse<TeamInviteResponse>>(`/teams/${teamId}/invites`, { targetUserId }) as unknown as ApiResponse<TeamInviteResponse>;
    return response.data;
};

// 팀 초대 목록 조회 (대기중인 초대)
export const getTeamInvites = async (teamId: number) => {
    const response = await client.get<ApiResponse<TeamInviteResponse[]>>(`/teams/${teamId}/invites`) as unknown as ApiResponse<TeamInviteResponse[]>;
    return response.data;
};

// 초대 취소
export const cancelInvite = async (teamId: number, inviteId: number) => {
    await client.delete<ApiResponse<void>>(`/teams/${teamId}/invites/${inviteId}`);
};

// 사용자 검색 (초대용)
export const searchUsers = async (teamId: number, keyword: string) => {
    interface PageResponse<T> {
        content: T[];
        totalPages: number;
        totalElements: number;
        last: boolean;
    }
    const response = await client.get<ApiResponse<PageResponse<UserSearchResponse>>>(`/teams/${teamId}/users/search`, {
        params: { keyword }
    }) as unknown as ApiResponse<PageResponse<UserSearchResponse>>;
    return response.data.content;
};

// 팀원 추방
export const removeMember = async (teamId: number, userId: number) => {
    await client.delete<ApiResponse<void>>(`/teams/${teamId}/members/${userId}`);
};

// 받은 초대 목록 조회
export const getReceivedInvites = async (): Promise<TeamInviteResponse[]> => {
    const response = await client.get('/teams/invites/received') as any;
    if (response?.data && Array.isArray(response.data)) {
        return response.data;
    }
    if (Array.isArray(response)) {
        return response;
    }
    return [];
};

// 초대 응답 (수락/거절)
export const respondToInvite = async (inviteId: number, accept: boolean) => {
    const response = await client.put<ApiResponse<void>>(`/teams/invites/${inviteId}`, { accept }) as unknown as ApiResponse<void>;
    return response;
};

// 리더 위임
export const delegateLeader = async (teamId: number, newLeaderId: number) => {
    const response = await client.put<ApiResponse<void>>(`/teams/${teamId}/leader`, { newLeaderId }) as unknown as ApiResponse<void>;
    return response;
};
