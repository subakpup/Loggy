// 검색 관련 더미 데이터

export interface SearchResultItem {
    id: number;
    type: 'DECISION' | 'ISSUE' | 'MEETING';
    title: string;
    preview: string;
    team: string;
    date: string;
    author: string;
    tags: string[];
    matchRate: number;
}

// 검색 결과 더미 데이터
export const searchResults: SearchResultItem[] = [
    {
        id: 1, type: 'DECISION', title: "v1.0 정기 배포 일정 확정",
        preview: "금주 배포는 목요일 23시에 진행하며, 장애 발생 시 10분 내 롤백을 원칙으로 한다...",
        team: "Loggy 개발팀", date: "2026-01-29", author: "Loggy AI", tags: ["Release", "Urgent"], matchRate: 98
    },
    {
        id: 2, type: 'ISSUE', title: "로그인 API 타임아웃 이슈",
        preview: "소셜 로그인 시 간헐적으로 504 Gateway Timeout이 발생하는 문제에 대한 논의...",
        team: "백엔드 파트", date: "2026-01-25", author: "박백엔", tags: ["Bug", "API"], matchRate: 85
    },
    {
        id: 3, type: 'MEETING', title: "1월 4주차 주간 회의",
        preview: "이번 주 스프린트 목표 설정 및 지난 주 회고 진행...",
        team: "Loggy 개발팀", date: "2026-01-22", author: "주인님", tags: ["Weekly"], matchRate: 60
    },
];
