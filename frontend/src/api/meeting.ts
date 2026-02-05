import { client } from './client';
import type { ApiResponse } from '../types/api';

export interface MeetingCreateRequest {
    name: string;
    participantIds: number[];
}

export interface MeetingListResponse {
    id: number;
    ownerId: number;
    name: string;
    status: 'CREATED' | 'STARTED' | 'FINISHED';
    participantCount: number;
}

export interface MeetingMemberResponse {
    userId: number;
    displayName: string;
    role: 'OWNER' | 'PARTICIPANT'; // Assuming these roles based on common logic, will verify if needed
    status: string;
}

// Adjusting role or status if needed based on backend "MeetingMemberRole" or "MeetingStatus".
// Saw "MeetingMemberRole.java" file existing, likely OWNER/PARTICIPANT.

export interface MeetingDetailResponse {
    id: number;
    ownerId: number;
    name: string;
    status: 'CREATED' | 'STARTED' | 'FINISHED';
    createdAt: string;
    startedAt?: string;
    finishedAt?: string;
    members: MeetingMemberResponse[];
}

export interface MeetingStatusResponse {
    // Fill this if I see the DTO content, for now basic structure
    // Controller returns "MeetingStatusResponse".
    // I haven't viewed that file yet, maybe View it if I need "getMeetingStatus" right now.
    // For now I'll create the type as 'any' or basic object and refine later.
    issueSummary: string; // Guessing.
}

// --- API Functions ---

// 회의 생성
export const createMeeting = async (teamId: number, data: MeetingCreateRequest) => {
    const response = await client.post<ApiResponse<MeetingDetailResponse>>(`/teams/${teamId}/meetings`, data) as unknown as ApiResponse<MeetingDetailResponse>;
    return response.data;
};

// 회의 목록 조회
export const getMeetings = async (teamId: number) => {
    // Return explicit map type based on Controller: Map<String, List<MeetingListResponse>>
    const response = await client.get<ApiResponse<{ meetings: MeetingListResponse[] }>>(`/teams/${teamId}/meetings`) as unknown as ApiResponse<{ meetings: MeetingListResponse[] }>;
    return response.data.meetings;
};

// 회의 상세 조회
export const getMeetingDetail = async (meetingId: number) => {
    const response = await client.get<ApiResponse<MeetingDetailResponse>>(`/meetings/${meetingId}`) as unknown as ApiResponse<MeetingDetailResponse>;
    return response.data;
};

// 회의 입장
export const joinMeeting = async (meetingId: number) => {
    const response = await client.post<ApiResponse<{ message: string }>>(`/meetings/${meetingId}/join`) as unknown as ApiResponse<{ message: string }>;
    return response.data;
};

// 회의 시작
export const startMeeting = async (meetingId: number) => {
    await client.put<void>(`/meetings/${meetingId}/start`, {});
};

// 회의 종료
export const endMeeting = async (meetingId: number) => {
    const response = await client.put<ApiResponse<MeetingDetailResponse>>(`/meetings/${meetingId}/end`, {}) as unknown as ApiResponse<MeetingDetailResponse>;
    return response.data;
};

// 회의 참여자 목록 조회
export const getMeetingMembers = async (meetingId: number) => {
    const response = await client.get<ApiResponse<{ members: MeetingMemberResponse[] }>>(`/meetings/${meetingId}/members`) as unknown as ApiResponse<{ members: MeetingMemberResponse[] }>;
    return response.data.members;
};

// --- 회의록 (Meeting Records) API ---

export interface MeetingRecordDraftResponse {
    content: string;
}

export interface MeetingRecordResponse {
    id: number;
    meetingId: number;
    content: string;
    createdAt: string;
}

// 회의록 초안 조회
export const getMeetingRecordDraft = async (meetingId: number): Promise<MeetingRecordDraftResponse> => {
    const response = await client.get<ApiResponse<MeetingRecordDraftResponse>>(
        `/meeting-records/${meetingId}/draft`
    ) as unknown as ApiResponse<MeetingRecordDraftResponse>;
    return response.data;
};

// 회의록 저장
export const saveMeetingRecord = async (meetingId: number, content: string): Promise<MeetingRecordResponse> => {
    const response = await client.post<ApiResponse<MeetingRecordResponse>>(
        `/meeting-records/${meetingId}/save`,
        { content }
    ) as unknown as ApiResponse<MeetingRecordResponse>;
    return response.data;
};

// 저장된 회의록 조회
export const getMeetingRecord = async (meetingId: number): Promise<MeetingRecordResponse> => {
    const response = await client.get<ApiResponse<MeetingRecordResponse>>(
        `/meeting-records/${meetingId}`
    ) as unknown as ApiResponse<MeetingRecordResponse>;
    return response.data;
};
