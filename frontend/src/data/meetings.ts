import type { Meeting } from '../types';

export interface MeetingInfo {
    title: string;
    team: string;
    status: 'OPEN' | 'PLANNED' | 'CLOSED'; // Changed LIVE to OPEN
    desc: string;
    participants: number;
    duration: string;
    recordContent?: string;
}

export const meetingDetails: Record<number, MeetingInfo> = {
    1: {
        title: "v1.0 최종 배포 전략 회의",
        team: "Loggy 개발팀",
        status: "PLANNED",
        desc: "메인 서버 배포 시점 확정 및 롤백 시나리오 점검을 위한 긴급 회의입니다.",
        participants: 5,
        duration: "In Progress",
    },
    2: {
        title: "기능 명세서 2차 리뷰",
        team: "Loggy 개발팀",
        status: "CLOSED",
        desc: "회원가입/로그인 및 소셜 연동 파트 상세 정의.",
        participants: 4,
        duration: "1h 30m",
        recordContent: `
# 회의록: 기능 명세서 2차 리뷰

## 1. 회원가입 프로세스
- **이메일 인증**: SMTP 서버 설정 완료 후 즉시 적용.
  - 인증 코드는 6자리 숫자.
  - 유효시간 3분.
- **소셜 로그인**: Google 우선 적용, 추후 Kakao/Naver 추가.
  - OAuth 2.0 흐름 확인 완료.
        `
    },
    3: {
        title: "DB 스키마 설계 회의",
        team: "Loggy 개발팀",
        status: "CLOSED",
        desc: "User 테이블과 Team 테이블 관계 설정 논의.",
        participants: 3,
        duration: "2h",
        recordContent: `
# 회의록: DB 스키마 설계

## 1. User - Team 관계
- N:M 관계 해소를 위해 \`TeamMember\` 중간 테이블 사용.
        `
    }
};

// Based on Backend: IssueListResponse
export interface MeetingIssue {
    id: number;
    meetingId: number;
    name: string;
    status: 'OPEN' | 'CLOSED' | 'REOPENED';
    branchCount: number;
    subIssues: MeetingIssue[];
}

export const meetingIssues: MeetingIssue[] = [
    {
        id: 12,
        meetingId: 1,
        name: "배포 일정 논의 및 확정",
        status: 'OPEN',
        branchCount: 3,
        subIssues: [
            { id: 101, meetingId: 1, name: "롤백 시나리오 작성", status: 'OPEN', branchCount: 1, subIssues: [] },
            { id: 102, meetingId: 1, name: "배포 파이프라인 점검", status: 'CLOSED', branchCount: 0, subIssues: [] }
        ]
    },
    {
        id: 11,
        meetingId: 1,
        name: "로그인 API 명세 수정 건",
        status: 'CLOSED',
        branchCount: 2,
        subIssues: []
    },
    {
        id: 10,
        meetingId: 2,
        name: "랜딩 페이지 디자인 시안 컨펌",
        status: 'CLOSED',
        branchCount: 5,
        subIssues: []
    },
    {
        id: 9,
        meetingId: 2,
        name: "회원가입 약관 문구 검토",
        status: 'OPEN',
        branchCount: 0,
        subIssues: []
    },
    {
        id: 8,
        meetingId: 3,
        name: "User Table Indexing",
        status: 'OPEN',
        branchCount: 1,
        subIssues: []
    },
];

// Team 페이지용 미팅 목록
export const teamMeetings: Meeting[] = [
    {
        id: 1, name: "v1.0 최종 배포 전략 회의", description: "메인 서버 배포 시점 및 롤백 시나리오 점검",
        status: 'ACTIVE', tags: ["Release", "Urgent"],
        createdAt: "2024-03-20T09:00:00"
    },
    {
        id: 2, name: "기능 명세서 2차 리뷰", description: "회원가입/로그인 및 소셜 연동 파트 상세 정의",
        status: 'ENDED', tags: ["Planning", "Docs"],
        createdAt: "2024-03-19T14:00:00"
    },
    {
        id: 3, name: "DB 스키마 설계 회의", description: "User 테이블과 Team 테이블 관계 설정 논의",
        status: 'ENDED', tags: ["Backend", "Database"],
        createdAt: "2024-03-15T10:00:00"
    },
];
