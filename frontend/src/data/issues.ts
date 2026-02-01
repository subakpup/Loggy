// 이슈 관련 더미 데이터
import type { Message, Branch } from '../types';

// Issue 페이지용 메시지 초기값
export const issueMessagesInitial: Message[] = [
    { id: 1, user: "System", avatarColor: "bg-[#30363d]", content: "안건 #12 '배포 일정 논의'가 시작되었습니다.", timestamp: "14:05", type: 'NONE' },
    { id: 2, user: "박백엔", avatarColor: "bg-[#d29922]", content: "이번 배포는 금요일 오후가 좋을 것 같습니다.", timestamp: "14:06", type: 'OPINION' },
    { id: 3, user: "이프론트", avatarColor: "bg-[#db6d28]", content: "금요일은 롤백 대응이 힘들지 않을까요? 관련해서 브랜치 파서 얘기하죠.", timestamp: "14:07", type: 'QUESTION' },
];

// Issue 페이지용 브랜치 메시지 초기값
export const issueBranchMessagesInitial: Message[] = [
    { id: 101, user: "System", avatarColor: "bg-[#30363d]", content: "Branch created by 최QA", timestamp: "14:15", type: 'NONE' },
    { id: 102, user: "최QA", avatarColor: "bg-[#8b949e]", content: "여기서 목요일 배포에 대한 구체적인 시나리오를 짜봅시다.", timestamp: "14:16", type: 'INFO' },
];

// Issue 페이지용 브랜치 목록
export const issueBranches: Branch[] = [
    { id: 1, name: "deploy_thursday", desc: "목요일 배포안", author: "최QA", lastUpdate: "Just now" },
    { id: 2, name: "deploy_friday", desc: "금요일 배포안", author: "박백엔", lastUpdate: "5m ago" },
    { id: 3, name: "deploy_weekend", desc: "주말 새벽 배포안", author: "이프론트", lastUpdate: "1h ago" },
];
