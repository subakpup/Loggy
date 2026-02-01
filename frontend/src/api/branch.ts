import { client } from './client';

export interface BranchResponse {
    id: number;
    name: string;
    description?: string; // We added this to Backend
    status: string;
    createdBy: {
        id: number;
        displayName: string;
    };
    commitCount: number;
}

export const getBranches = async (issueId: number): Promise<BranchResponse[]> => {
    const response = await client.get<{ data: { branches: BranchResponse[] } }>(`/issues/${issueId}/branches`);
    return (response as any).data.branches;
};

export const createBranch = async (issueId: number, data: { name: string; description?: string }): Promise<BranchResponse> => {
    const response = await client.post<{ data: BranchResponse }>(`/issues/${issueId}/branches`, data);
    return (response as any).data;
};

export const joinBranch = async (branchId: number): Promise<void> => {
    await client.post(`/branches/${branchId}/join`);
};
