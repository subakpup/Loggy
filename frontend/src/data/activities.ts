// 활동 로그 관련 더미 데이터

export interface Activity {
    id: number;
    type: 'COMMIT' | 'PR' | 'MEETING' | 'COMMENT';
    title: string;
    time: string;
    repo: string;
}

// MyPage용 활동 로그
export const activities: Activity[] = [
    { id: 1, type: 'COMMIT', title: "Created new branch 'feature/login'", time: "2 hours ago", repo: "Loggy Core" },
    { id: 2, type: 'PR', title: "Merged PR #12 into main", time: "5 hours ago", repo: "Loggy Core" },
    { id: 3, type: 'MEETING', title: "Attended 'v1.0 Release Meeting'", time: "1 day ago", repo: "Loggy Team" },
    { id: 4, type: 'COMMENT', title: "Commented on issue #8", time: "2 days ago", repo: "Design System" },
];

// 컨트리뷰션 레벨 생성 함수
export const generateContributionLevel = (): number => {
    return Math.random() > 0.7 ? Math.floor(Math.random() * 4) : 0;
};
