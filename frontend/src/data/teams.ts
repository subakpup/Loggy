// 팀 관련 더미 데이터
import type { Team } from '../types';

// 메인 페이지용 팀 데이터 (상세 정보 포함)
export interface TeamWithDetails extends Team {
    activeMeetings: number;
    members: number;
    tags: string[];
}

export const teamsWithDetails: TeamWithDetails[] = [
    {
        id: 1,
        name: "Loggy 개발팀",
        desc: "졸업작품 프로젝트 메인 개발팀",
        role: "Leader",
        activeMeetings: 1,
        members: 4,
        tags: ["Frontend", "Backend"],
        createdAt: "2024-01-15T09:00:00"
    },
    {
        id: 2,
        name: "알고리즘 스터디",
        desc: "매주 수요일 코테 준비",
        role: "Member",
        activeMeetings: 0,
        members: 6,
        tags: ["Java", "Python"],
        createdAt: "2024-02-01T18:30:00"
    },
    {
        id: 3,
        name: "사이드 프로젝트 A",
        desc: "React Native 앱 개발",
        role: "Member",
        activeMeetings: 0,
        members: 3,
        tags: ["React", "Mobile"],
        createdAt: "2024-03-10T14:00:00"
    },
];

// 브랜치 페이지용 간소화된 팀 목록
export interface TeamSimple {
    id: number;
    name: string;
    role: 'Leader' | 'Member';
    isActive: boolean;
}

export const teamsSimple: TeamSimple[] = [
    { id: 1, name: "Loggy 개발팀", role: "Leader", isActive: true },
    { id: 2, name: "알고리즘 스터디", role: "Member", isActive: false },
];
