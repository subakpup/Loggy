import { client } from './client';
import type { ApiResponse } from '../types/api';

export interface IssueListResponse {
    id: number;
    name: string;
    status: string;
    branchCount: number;
    subIssues: IssueListResponse[];
}

export interface IssueCreateRequest {
    name: string;
    detail: string;
    maintainerId?: number | null;
}

// 하위 안건 생성 Request 타입
export interface SubIssueCreateRequest {
    name: string;
    detail?: string;
}

// 하위 안건 Response 타입 (백엔드 SubIssueResponse 기반)
export interface SubIssueResponse {
    id: number;
    name: string;
    detail?: string;
    status: string;
}

export interface IssueDetailResponse {
    id: number;
    name: string;
    detail: string;
    status: string;
    parentIssueId: number | null;
    maintainer: {
        id: number;
        displayName: string;
    } | null;
    createdBy: {
        id: number;
        displayName: string;
    };
    createdAt: string;
    updatedAt: string;
    closedAt: string | null;
    subIssues: IssueListResponse[];
}

export interface DecisionRecordResponse {
    id: number;
    issueName: string;
    routes: string;
    decider: string;
    decisionOpinion: string[];
    decisionReason: string;
    prReason: string[];
    todos: string[];
    aiCommitSummary: string;
    createdAt: string;
}

export const getIssueDetail = async (issueId: number): Promise<IssueDetailResponse> => {
    const response = await client.get<{ data: IssueDetailResponse }>(`/issues/${issueId}`);
    // @ts-ignore - The client interceptor returns data, but types might be tricky with axios wrappers. 
    // Adjusted: client returns response.data which is { status:..., data: ... } usually in our ApiResponseDto
    // Let's assume the standard valid response structure.
    // Actually, client.interceptors.response.use(r => r.data) means it returns the body.
    // The body is ApiResponseDto<T> { status, msg, data: T }
    return (response as any).data;
};

export const updateIssue = async (issueId: number, data: { name: string; detail: string }): Promise<IssueDetailResponse> => {
    const response = await client.put<{ data: IssueDetailResponse }>(`/issues/${issueId}`, data);
    return (response as any).data;
};

export const getIssues = async (meetingId: number): Promise<IssueListResponse[]> => {
    const response = await client.get<ApiResponse<{ issues: IssueListResponse[] }>>(`/meetings/${meetingId}/issues`) as unknown as ApiResponse<{ issues: IssueListResponse[] }>;
    return response.data.issues;
};

export const createIssue = async (meetingId: number, data: IssueCreateRequest): Promise<IssueDetailResponse> => {
    const response = await client.post<ApiResponse<IssueDetailResponse>>(`/meetings/${meetingId}/issues`, data) as unknown as ApiResponse<IssueDetailResponse>;
    return response.data;
};

// 하위 안건 생성 API
export const createSubIssue = async (
    issueId: number,
    data: SubIssueCreateRequest
): Promise<SubIssueResponse> => {
    const response = await client.post<ApiResponse<SubIssueResponse>>(
        `/issues/${issueId}/sub-issues`,
        data
    ) as unknown as ApiResponse<SubIssueResponse>;
    return response.data;
};

// 결정문 조회
export const getDecisionRecord = async (issueId: number): Promise<DecisionRecordResponse> => {
    const response = await client.get<ApiResponse<DecisionRecordResponse>>(
        `/issues/${issueId}/decision-record`
    ) as unknown as ApiResponse<DecisionRecordResponse>;
    return response.data;
};

// 안건 재오픈
export const reopenIssue = async (issueId: number): Promise<void> => {
    await client.put(`/issues/${issueId}/reopen`);
};

export interface ProposalCreateRequest {
    branches: number[];
    prReason: string[];
}

// PR 생성 API
export const createProposal = async (issueId: number, data: ProposalCreateRequest): Promise<void> => {
    await client.post(`/issues/${issueId}/proposals`, data);
};

// PR 상세 조회
export interface ProposalDetailResponse {
    id: number;
    branches: number[];
    prReason: string[];
}

export const getProposalDetail = async (proposalId: number): Promise<ProposalDetailResponse> => {
    const response = await client.get<ApiResponse<ProposalDetailResponse>>(
        `/proposals/${proposalId}`
    ) as unknown as ApiResponse<ProposalDetailResponse>;
    return response.data;
};

// PR 검토 (승인/거절)
export type ReviewStatus = 'ACCEPTED' | 'REJECTED';

export interface ProposalReviewRequest {
    status: ReviewStatus;
    comment: string;
}

export interface ProposalReviewResponse {
    reviewId: number;
    statusUrl: string | null;
}

export const reviewProposal = async (proposalId: number, data: ProposalReviewRequest): Promise<ProposalReviewResponse> => {
    const response = await client.post<ApiResponse<ProposalReviewResponse>>(
        `/proposals/${proposalId}/decision-record`,
        data
    ) as unknown as ApiResponse<ProposalReviewResponse>;
    return response.data;
};

// 결정문 상태 조회 (폴링용)
export type DecisionStatus = 'NOT_STARTED' | 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED' | 'UNKNOWN';

export interface DecisionStatusResponse {
    issueId: number;
    decisionRecordId: number;
    status: DecisionStatus;
    ready: boolean;
    errorMessage: string | null;
}

export const getDecisionRecordStatus = async (issueId: number): Promise<DecisionStatusResponse> => {
    const response = await client.get<ApiResponse<DecisionStatusResponse>>(
        `/issues/${issueId}/decision-record/status`
    ) as unknown as ApiResponse<DecisionStatusResponse>;
    return response.data;
};
