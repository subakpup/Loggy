import { client } from './client';

interface ApiResponse<T> {
    success: boolean;
    data: T;
    msg: string;
    errorCode?: string;
}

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
