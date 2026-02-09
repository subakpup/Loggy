import { client } from './client';
import type { ApiResponse } from '../types/api';

// 타입 정의
export type IssueStatus = 'OPEN' | 'IN_REVIEW' | 'CLOSED' | 'REOPENED';
export type BranchStatus = 'INPROGRESS' | 'ACCEPTED' | 'REJECTED';
export type ChatType = 'INFO' | 'OPINION' | 'QUESTION' | 'ANSWER' | 'TODO' | 'SYSTEM';
export type ReviewStatus = 'ACCEPTED' | 'REJECTED';

export interface HistoryBranch {
    id: number;
    name: string;
    status: BranchStatus;
    createdAt: string;
}

export interface HistoryIssue {
    id: number;
    name: string;
    status: IssueStatus;
    parentIssueId: number | null;
    children: HistoryIssue[];
    branches: HistoryBranch[];
}

export interface GitGraphResponse {
    meeting: { id: number; name: string };
    issues: HistoryIssue[];
}

export interface CommitChat {
    id: number;
    userName: string;
    chatType: ChatType;
    content: string;
    sendAt: string;
}

// Decision Record 타입
export interface DecisionRecord {
    id: number;
    issueName: string;
    routes: string | null;
    decider: string;
    decisionOpinion: string[] | null;
    decisionReason: string | null;
    prReason: string[] | null;
    todos: string[] | null;
    aiCommitSummary: string | null;
    createdAt: string;
}

// Review 정보
export interface ReviewHistory {
    id: number;
    status: ReviewStatus;
    comment: string | null;
    reviewerName: string;
    createdAt: string;
}

// PR 정보
export interface ProposalHistory {
    id: number;
    title: string;
    creatorName: string;
    prReason: string[] | null;
    createdAt: string;
    review: ReviewHistory | null;
}

export interface IssueDetailResponse {
    decisionRecord: DecisionRecord | null;
    commitChats: CommitChat[];
}

export interface BranchDetailResponse {
    commitChats: CommitChat[];
    proposal: ProposalHistory | null;
}

// API 함수
export const getGitGraph = async (meetingId: number): Promise<GitGraphResponse> => {
    const response = await client.get<ApiResponse<GitGraphResponse>>(
        `/history/git-graph/${meetingId}`
    ) as unknown as ApiResponse<GitGraphResponse>;
    return response.data;
};

export const getHistoryIssueDetail = async (issueId: number): Promise<IssueDetailResponse> => {
    const response = await client.get<ApiResponse<IssueDetailResponse>>(
        `/history/issue-detail/${issueId}`
    ) as unknown as ApiResponse<IssueDetailResponse>;
    return response.data;
};

export const getHistoryBranchDetail = async (branchId: number): Promise<BranchDetailResponse> => {
    const response = await client.get<ApiResponse<BranchDetailResponse>>(
        `/history/branch-detail/${branchId}`
    ) as unknown as ApiResponse<BranchDetailResponse>;
    return response.data;
};

// 회의록 조회 API
export const getMeetingRecord = async (meetingId: number): Promise<{ content: string | null }> => {
    const response = await client.get<ApiResponse<{ content: string | null }>>(
        `/history/meeting-detail/${meetingId}`
    ) as unknown as ApiResponse<{ content: string | null }>;
    return response.data;
};
