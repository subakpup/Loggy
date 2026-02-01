import type { TeamMember } from '../types';

export const teamMembers: TeamMember[] = [
    {
        userId: 1,
        displayName: "주인님",
        email: "owner@loggy.com",
        role: "LEADER",
        joinedAt: "2024-01-01T09:00:00"
    },
    {
        userId: 2,
        displayName: "박백엔",
        email: "backend@loggy.com",
        role: "MEMBER",
        joinedAt: "2024-01-15T10:30:00"
    },
    {
        userId: 3,
        displayName: "정디자",
        email: "design@loggy.com",
        role: "MEMBER",
        joinedAt: "2024-02-01T14:00:00"
    },
    {
        userId: 4,
        displayName: "최QA",
        email: "qa@loggy.com",
        role: "MEMBER",
        joinedAt: "2024-02-10T11:20:00"
    },
];
