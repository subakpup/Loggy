// 알림 관련 더미 데이터
import type { Notification } from '../types';

export const initialNotifications: Notification[] = [
    { id: 1, type: 'MEETING_START', content: "'v1.0 배포 회의'가 시작되었습니다.", time: "Now", read: false },
    { id: 2, type: 'PR', content: "박백엔님이 PR #12를 요청했습니다.", time: "10m ago", read: false },
    { id: 3, type: 'MENTION', content: "@주인님 디자인 시안 확인 부탁드려요.", time: "1h ago", read: false },
    { id: 4, type: 'FRIEND_REQ', content: "김개발님이 친구 요청을 보냈습니다.", time: "2h ago", read: true },
    { id: 5, type: 'ISSUE_REOPEN', content: "이슈 #5 '로그인 버그'가 다시 열렸습니다.", time: "1d ago", read: true },
    { id: 6, type: 'TEAM_INVITE', content: "'해커톤 1팀' 초대가 도착했습니다.", time: "2d ago", read: true },
];
