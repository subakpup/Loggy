// 채팅 메시지 관련 더미 데이터
import type { Message, ChatMsg, CommitLog } from '../types';

// Branch 페이지용 메시지 초기값
export const branchMessagesInitial: Message[] = [
    { id: 1, user: "System", avatarColor: "bg-[#30363d]", content: "Branch 'deploy_thursday' created by 최QA", timestamp: "14:15", type: 'NONE' },
    { id: 2, user: "최QA", avatarColor: "bg-[#8b949e]", content: "목요일 배포가 안전한 이유는 금요일 하루종일 대응이 가능하기 때문입니다.", timestamp: "14:16", type: 'OPINION' },
    { id: 3, user: "박백엔", avatarColor: "bg-[#d29922]", content: "동의합니다. 하지만 목요일 트래픽이 가장 높은 날이라 리스크가 있습니다.", timestamp: "14:18", type: 'INFO' },
    { id: 4, user: "주인님", avatarColor: "bg-[#58a6ff]", content: "그럼 트래픽이 빠지는 밤 11시에 배포하는 건 어때요?", timestamp: "14:20", type: 'QUESTION' },
    { id: 5, user: "최QA", avatarColor: "bg-[#8b949e]", content: "좋습니다. 밤 11시 배포 후 1시간 모니터링 진행하죠.", timestamp: "14:21", type: 'OPINION' },
    { id: 6, user: "주인님", avatarColor: "bg-[#58a6ff]", content: "배포 시나리오 문서 업데이트해두겠습니다.", timestamp: "14:22", type: 'TODO' },
];

// Branch 페이지용 커밋 로그
export const branchCommitLogs: CommitLog[] = [
    { id: 2, type: 'OPINION', message: "목요일 배포: 금요일 대응 가능 확보", author: "최QA", hash: "7f1a2b", timestamp: "14:16" },
    { id: 3, type: 'INFO', message: "목요일 트래픽 최고조 리스크 존재", author: "박백엔", hash: "8c2d3e", timestamp: "14:18" },
    { id: 4, type: 'QUESTION', message: "심야(23시) 배포 가능 여부?", author: "주인님", hash: "9d3e4f", timestamp: "14:20" },
    { id: 5, type: 'OPINION', message: "23시 배포 및 1시간 모니터링 확정", author: "최QA", hash: "0e4f5a", timestamp: "14:21" },
    { id: 6, type: 'TODO', message: "배포 시나리오 문서 현행화", author: "주인님", hash: "1f5a6b", timestamp: "14:22" },
];

// DM 페이지용 채팅 메시지 초기값
export const dmMessagesInitial: ChatMsg[] = [
    { id: 1, sender: 'me', text: "백엔님, 이번 로그인 API 응답값 수정되었나요?", time: "14:00", read: true },
    { id: 2, sender: 'other', text: "네! JWT 토큰 만료 시간 포함해서 리턴하도록 변경했습니다.", time: "14:05", read: true },
    { id: 3, sender: 'me', text: "확인했습니다. 스웨거 문서도 업데이트 되었나요?", time: "14:06", read: true },
    { id: 4, sender: 'other', text: "지금 막 업데이트하고 푸시했어요. 확인해보세요!", time: "14:10", read: true },
    { id: 5, sender: 'other', text: "혹시 이슈 있으면 바로 말해주세요.", time: "14:11", read: true },
];
