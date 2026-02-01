// 친구 관련 더미 데이터
import type { Friend } from '../types';

// 메인 페이지용 친구 목록 (상태 메시지 포함)
export interface FriendWithStatusMsg extends Friend {
    msg: string;
}

export const friendsWithStatus: FriendWithStatusMsg[] = [
    { id: 1, name: "박백엔", status: "online", msg: "API 명세서 수정 중..." },
    { id: 2, name: "이프론트", status: "away", msg: "잠시 커피 타임" },
    { id: 3, name: "최QA", status: "offline", msg: "퇴근했습니다." },
    { id: 4, name: "정디자", status: "online", msg: "피그마 확인 부탁해요" },
];

// DM 페이지용 친구 목록 (채팅 정보 포함)
export interface FriendWithChat extends Friend {
    avatarColor: string;
    role: string;
    lastMsg: string;
    time: string;
    unread: number;
}

export const friendsWithChat: FriendWithChat[] = [
    {
        id: 1, name: "박백엔", role: "Backend Dev", status: 'online',
        avatarColor: "bg-[#d29922]", lastMsg: "API 명세서 깃헙에 올렸어",
        time: "2m", unread: 0
    },
    {
        id: 2, name: "이프론트", role: "Frontend Dev", status: 'away',
        avatarColor: "bg-[#db6d28]", lastMsg: "디자인 시안 확인 부탁해",
        time: "1h", unread: 3
    },
    {
        id: 3, name: "최QA", role: "QA Engineer", status: 'offline',
        avatarColor: "bg-[#8b949e]", lastMsg: "퇴근합니다~ 내일 뵈어요",
        time: "5h", unread: 0
    },
    {
        id: 4, name: "정디자", role: "Designer", status: 'online',
        avatarColor: "bg-[#a371f7]", lastMsg: "로고 색상 코드 보냈습니다.",
        time: "1d", unread: 0
    },
];
