import { client } from './client';

export interface IssueDetailResponse {
    id: number;
    name: string;
    detail: string;
    status: string;
    // Add other fields as needed based on DTO
    maintainer: {
        id: number;
        displayName: string;
    };
    createdBy: {
        id: number;
        displayName: string;
    };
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
