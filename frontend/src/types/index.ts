// Basic User Interface
export interface User {
  id: number;
  name: string;
  email: string;
  avatarColor: string;
}

// 커밋 타입 (백엔드 ChatType과 동기화)
export type CommitType = 'NONE' | 'INFO' | 'OPINION' | 'QUESTION' | 'ANSWER' | 'TODO' | 'SYSTEM';

// 상태 타입
export type OnlineStatus = 'online' | 'busy' | 'away' | 'offline';

// 메시지 인터페이스
export interface Message {
  id: number;
  user: string;
  avatarColor: string;
  content: string;
  timestamp: string;
  type: CommitType;
}

// 브랜치 인터페이스
export interface Branch {
  id: number;
  name: string;
  desc: string;
  author: string;
  lastUpdate: string;
}

// 팀 인터페이스
export interface Team {
  id: number;
  name: string;
  desc?: string;
  role: 'Leader' | 'Member';
  activeMeetings?: number;
  members?: number;
  tags?: string[];
  isActive?: boolean;
  createdAt?: string;
}

// 친구 인터페이스
export interface Friend {
  id: number;
  name: string;
  status: OnlineStatus;
  msg?: string;
  avatarColor?: string;
  role?: string;
  lastMsg?: string;
  time?: string;
  unread?: number;
}

// 알림 타입
export type NotiType = 'PR' | 'FRIEND_REQ' | 'TEAM_INVITE' | 'MEETING_INVITE' | 'MEETING_START' | 'MENTION' | 'ISSUE_REOPEN';

// 알림 인터페이스
export interface Notification {
  id: number;
  type: NotiType;
  content: string;
  time: string;
  read: boolean;
  // 딥링크용
  teamId?: number | null;
  refId?: number | null;
  refDetailId?: number | null;
}

// 커밋 로그 인터페이스
export interface CommitLog {
  id: number;
  type: CommitType;
  message: string;
  author: string;
  hash: string;
  timestamp: string;
}

// 채팅 메시지 인터페이스 (DM용)
export interface ChatMsg {
  id: number;
  sender: 'me' | 'other';
  text: string;
  time: string;
  read: boolean;
}

// 이슈 인터페이스
export interface Issue {
  id: number;
  title: string;
  status?: 'open' | 'closed' | 'merged';
  author?: string;
  timestamp?: string;
}

// 미팅 인터페이스
export interface Meeting {
  id: number;
  name: string;
  status: 'ACTIVE' | 'SCHEDULED' | 'ENDED' | 'STARTED';
  ownerId?: number;
  createdAt?: string;
  // Deprecated UI fields
  description?: string;
  tags?: string[];
  participants?: number;
  date?: string;
  time?: string;
}

// PR 상태 타입
export type PRStatus = 'OPEN' | 'MERGED' | 'CLOSED';

// 리뷰 상태 타입
export type ReviewStatus = 'APPROVED' | 'CHANGES_REQUESTED' | 'COMMENTED' | 'PENDING';

// 리뷰 인터페이스
export interface Review {
  id: number;
  author: string;
  status: ReviewStatus;
  comment?: string;
  timestamp?: string;
}

// 검색 결과 인터페이스
export interface SearchResult {
  id: number;
  type: 'decision' | 'issue' | 'meeting' | 'team';
  title: string;
  description?: string;
  timestamp?: string;
}

// 결정 인터페이스
export interface Decision {
  id: number;
  title: string;
  context: string;
  decision: string;
  consequences?: string[];
  timestamp?: string;
}

// 팀 멤버 인터페이스
export type InviteStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'CANCELED' | 'EXPIRED' | 'ACTIVE';

export interface TeamMember {
  userId: number;
  displayName: string;
  email: string;
  role: 'LEADER' | 'MEMBER';
  status?: InviteStatus; // Add status field
  joinedAt: string;
}

// 팀 상세 정보 인터페이스
export interface TeamDetail {
  id: number;
  name: string;
  leaderId: number;
  createdAt: string;
  members: TeamMember[];
}
