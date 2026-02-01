// 브랜치 관련 더미 데이터
import type { Branch } from '../types';

// 공통 브랜치 목록
export const branches: Branch[] = [
    { id: 1, name: "deploy_thursday", desc: "목요일 배포안", author: "최QA", lastUpdate: "Just now" },
    { id: 2, name: "deploy_friday", desc: "금요일 배포안", author: "박백엔", lastUpdate: "5m ago" },
    { id: 3, name: "deploy_weekend", desc: "주말 새벽 배포안", author: "이프론트", lastUpdate: "1h ago" },
];

// PR용 선택된 브랜치
export interface SelectedBranch {
    id: number;
    name: string;
    author: string;
}

export const selectedBranches: SelectedBranch[] = [
    { id: 1, name: "deploy_thursday", author: "최QA" },
    { id: 2, name: "risk_analysis", author: "박백엔" }
];
