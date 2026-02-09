import { client } from './client';
import type { ApiResponse } from '../types/api';

export interface DashboardSummaryResponse {
  openIssueCount: number;
  pendingReviewCount: number;
}

export const getDashboardSummary = async (): Promise<DashboardSummaryResponse> => {
  const response = await client.get<ApiResponse<DashboardSummaryResponse>>('/dashboard/summary') as unknown as ApiResponse<DashboardSummaryResponse>;
  return response.data;
};
