import type { CommitType, OnlineStatus, NotiType } from '../types';
import { Info, MessageSquare, HelpCircle, CheckSquare, GitPullRequest, UserPlus, Users, Calendar, Play, AtSign, RotateCcw, Bell } from 'lucide-react';
import React from 'react';

// 커밋 타입별 스타일
export interface TagStyle {
  bg: string;
  border: string;
  text: string;
  icon: React.ReactNode;
}

export const getTagStyle = (type: CommitType): TagStyle => {
  switch (type) {
    case 'INFO':
      return {
        bg: 'bg-[#1f6feb]/20',
        border: 'border-[#58a6ff]',
        text: 'text-[#58a6ff]',
        icon: React.createElement(Info, { size: 14 })
      };
    case 'OPINION':
      return {
        bg: 'bg-[#238636]/20',
        border: 'border-[#3fb950]',
        text: 'text-[#3fb950]',
        icon: React.createElement(MessageSquare, { size: 14 })
      };
    case 'QUESTION':
      return {
        bg: 'bg-[#d29922]/20',
        border: 'border-[#d29922]',
        text: 'text-[#d29922]',
        icon: React.createElement(HelpCircle, { size: 14 })
      };
    case 'TODO':
      return {
        bg: 'bg-[#bd561d]/20',
        border: 'border-[#f78166]',
        text: 'text-[#f78166]',
        icon: React.createElement(CheckSquare, { size: 14 })
      };
    default:
      return {
        bg: '',
        border: '',
        text: '',
        icon: null
      };
  }
};

// 온라인 상태별 스타일
export const getStatusStyle = (status: OnlineStatus): string => {
  switch (status) {
    case 'online':
      return 'bg-[#3fb950] shadow-[0_0_8px_#3fb950]';
    case 'busy':
      return 'bg-[#f85149] shadow-[0_0_8px_#f85149]';
    case 'away':
      return 'bg-[#d29922] shadow-[0_0_8px_#d29922]';
    case 'offline':
      return 'bg-[#8b949e]';
    default:
      return 'bg-[#8b949e]';
  }
};

// 알림 타입별 스타일
export interface NotiStyle {
  icon: React.ReactNode;
  color: string;
  bg: string;
  border: string;
}

export const getNotiStyle = (type: NotiType): NotiStyle => {
  switch (type) {
    case 'PR':
      return {
        icon: React.createElement(GitPullRequest, { size: 14 }),
        color: 'text-[#a371f7]',
        bg: 'bg-[#a371f7]/10',
        border: 'border-[#a371f7]/30'
      };
    case 'FRIEND_REQ':
      return {
        icon: React.createElement(UserPlus, { size: 14 }),
        color: 'text-[#3fb950]',
        bg: 'bg-[#3fb950]/10',
        border: 'border-[#3fb950]/30'
      };
    case 'TEAM_INVITE':
      return {
        icon: React.createElement(Users, { size: 14 }),
        color: 'text-[#58a6ff]',
        bg: 'bg-[#58a6ff]/10',
        border: 'border-[#58a6ff]/30'
      };
    case 'MEETING_INVITE':
      return {
        icon: React.createElement(Calendar, { size: 14 }),
        color: 'text-[#d29922]',
        bg: 'bg-[#d29922]/10',
        border: 'border-[#d29922]/30'
      };
    case 'MEETING_START':
      return {
        icon: React.createElement(Play, { size: 14, fill: 'currentColor' }),
        color: 'text-[#f78166]',
        bg: 'bg-[#f78166]/10',
        border: 'border-[#f78166]/30 animate-pulse'
      };
    case 'MENTION':
      return {
        icon: React.createElement(AtSign, { size: 14 }),
        color: 'text-[#db6d28]',
        bg: 'bg-[#db6d28]/10',
        border: 'border-[#db6d28]/30'
      };
    case 'ISSUE_REOPEN':
      return {
        icon: React.createElement(RotateCcw, { size: 14 }),
        color: 'text-[#f78166]',
        bg: 'bg-[#f78166]/10',
        border: 'border-[#f78166]/30'
      };
    default:
      return {
        icon: React.createElement(Bell, { size: 14 }),
        color: 'text-gray-400',
        bg: 'bg-gray-800',
        border: 'border-gray-700'
      };
  }
};

// 공통 색상
export const colors = {
  background: {
    primary: '#0d1117',
    secondary: '#161b22',
    tertiary: '#21262d',
  },
  border: {
    primary: '#30363d',
    secondary: '#8b949e',
  },
  text: {
    primary: '#c9d1d9',
    secondary: '#8b949e',
    accent: '#58a6ff',
  },
  accent: {
    blue: '#58a6ff',
    green: '#3fb950',
    purple: '#a371f7',
    orange: '#f78166',
    yellow: '#d29922',
  },
};

// 공통 클래스
export const classes = {
  // 기본 컨테이너
  container: 'bg-[#0d1117] text-[#c9d1d9] font-sans',

  // 글래스모피즘 효과
  glass: 'bg-[#161b22]/60 backdrop-blur-xl',
  glassDark: 'bg-[#0d1117]/80 backdrop-blur-md',

  // 카드
  card: 'bg-[#161b22] border border-[#30363d] rounded-xl',
  cardHover: 'hover:border-[#8b949e] transition-colors',

  // 입력
  input: 'bg-[#0d1117] border border-[#30363d] rounded-md text-sm text-[#c9d1d9] focus:outline-none focus:border-[#58a6ff] transition-all',

  // 버튼
  buttonPrimary: 'bg-[#238636] hover:bg-[#2ea043] text-white font-bold transition-colors',
  buttonSecondary: 'bg-[#21262d] hover:bg-[#30363d] text-[#c9d1d9] border border-[#30363d] transition-colors',
};
