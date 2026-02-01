// PR 관련 더미 데이터
import type { Review } from '../types';

export interface PRInfo {
    id: number;
    title: string;
    author: string;
    description: string;
    createdAt: string;
    base: string;
    compare: string;
}

// PR 기본 정보
export const prInfo: PRInfo = {
    id: 1,
    title: "목요일 밤 11시 배포 및 모니터링 확정안",
    author: "주인님",
    description: "브랜치 deploy_thursday의 의견을 메인으로 채택하고, deploy_friday의 리스크 분석 내용을 반영하여 최종안을 도출했습니다.",
    createdAt: "Jan 29, 14:30",
    base: "main",
    compare: "deploy_thursday"
};

// PR용 리뷰 초기값
export interface ReviewWithAvatar extends Review {
    avatarColor: string;
}

export const prReviewsInitial: ReviewWithAvatar[] = [
    { id: 1, author: "최QA", avatarColor: "bg-[#8b949e]", status: 'APPROVED', comment: "시나리오 완벽합니다. 목요일 스케줄 비워둘게요.", timestamp: "14:35" },
    { id: 2, author: "박백엔", avatarColor: "bg-[#d29922]", status: 'COMMENTED', comment: "롤백 스크립트만 미리 준비되면 문제 없을 듯.", timestamp: "14:40" },
];
