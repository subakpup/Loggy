// 로그인 사용자 더미 데이터

export interface CurrentUser {
    id: number;
    name: string;
    nickname: string;
    email: string;
    avatarColor: string;
    initials: string;
    role: string;
    status: 'online' | 'away' | 'offline';
    bio: string;
    location: string;
    github: string;
    website: string;
    achievements: string[];
    stats: {
        totalCommits: number;
        prsMerged: number;
        issuesSolved: number;
        contributions: number;
    };
    createdAt: string;
}

// 현재 로그인한 사용자 정보
export const currentUser: CurrentUser = {
    id: 1,
    name: "함지수",
    nickname: "GitMaster",
    email: "master@loggy.com",
    avatarColor: "bg-gradient-to-br from-[#58a6ff] to-[#a371f7]",
    initials: "JS",
    role: "Leader",
    status: 'online',
    bio: "Full Stack Developer building the Loggy Universe.",
    location: "Seoul, Korea",
    github: "@master_dev",
    website: "loggy.io",
    achievements: [
        "🚀 Beta Tester",
        "🌲 Forest Master",
        "🔥 100 Commits"
    ],
    stats: {
        totalCommits: 452,
        prsMerged: 38,
        issuesSolved: 128,
        contributions: 1234
    },
    createdAt: "2024-01-15"
};
