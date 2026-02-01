// DM 팝업 관련 더미 데이터

// --- 타입 정의 ---
export interface DmFriend {
    id: number;
    name: string;
    status: 'online' | 'away' | 'offline';
    avatarColor: string;
    lastMsg: string;
    time: string;
    unread: number;
}

export interface ChatMsg {
    id: number;
    sender: 'me' | 'other';
    text: string;
    time: string;
}

// 더미 데이터: DM 팝업 친구 목록
export const dmFriends: DmFriend[] = [
    { id: 1, name: "박백엔", status: 'online', avatarColor: "bg-[#d29922]", lastMsg: "API 명세서 확인했어?", time: "2m", unread: 2 },
    { id: 2, name: "이프론트", status: 'away', avatarColor: "bg-[#db6d28]", lastMsg: "디자인 시안 좀...", time: "1h", unread: 0 },
    { id: 3, name: "최QA", status: 'online', avatarColor: "bg-[#8b949e]", lastMsg: "버그 리포트 올림", time: "3h", unread: 0 },
    { id: 4, name: "정디자", status: 'offline', avatarColor: "bg-[#a371f7]", lastMsg: "퇴근합니다~", time: "1d", unread: 0 },
];

// 더미 데이터: 초기 채팅 내용 (박백엔과의 대화 예시)
export const initialChatHistory: ChatMsg[] = [
    { id: 1, sender: 'other', text: "함지수님, 로그인 API 명세서 확인했어?", time: "14:20" },
    { id: 2, sender: 'other', text: "파라미터가 좀 바뀐 것 같은데.", time: "14:21" },
];
