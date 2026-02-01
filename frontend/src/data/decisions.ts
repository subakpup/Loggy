// 결정문 관련 더미 데이터

export interface DecisionRecord {
    id: number;
    issueId: number;
    title: string;
    status: 'ACCEPTED' | 'REJECTED';
    summary: string;
    context: string;
    decision: string;
    consequences: string[];
    date: string;
    author: string;
}

export interface MeetingMinutes {
    meetingTitle: string;
    date: string;
    participants: string[];
    decisions: DecisionRecord[];
    actionItems: string[];
}

// 결정문 데이터
export const decisionRecord: DecisionRecord = {
    id: 101,
    issueId: 12,
    title: "v1.0 정기 배포 일정 및 롤백 정책 확정",
    status: 'ACCEPTED',
    summary: "금주 배포는 목요일 23시에 진행하며, 장애 발생 시 10분 내 롤백을 원칙으로 한다.",
    context: "사용자 트래픽이 집중되는 금요일 오후 배포 시 장애 대응 리스크가 큼. 안전한 배포 시간대와 대응 매뉴얼 확정이 필요함.",
    decision: "매주 목요일 23시를 정기 배포 시간으로 확정하고, 배포 직후 1시간 동안 필수 기능(로그인, 결제) 집중 모니터링을 수행한다. (채택된 브랜치: deploy_thursday)",
    consequences: [
        "👍 금요일 업무 시간에 핫픽스 대응이 가능하여 안정성 확보",
        "👍 트래픽이 적은 심야 시간대라 배포 영향도 최소화",
        "⚠️ 심야 작업으로 인한 담당자 피로도 증가 (→ 금요일 유연 근무로 보완)"
    ],
    date: "2026-01-29",
    author: "Loggy AI"
};

// 회의록 데이터
export const meetingMinutes: MeetingMinutes = {
    meetingTitle: "v1.0 최종 배포 전략 회의",
    date: "Jan 29, 2026 14:00 - 15:30",
    participants: ["주인님(Leader)", "박백엔", "이프론트", "최QA"],
    decisions: [decisionRecord],
    actionItems: [
        "[주인님] 배포 시나리오 문서 노션에 업데이트 (Due: Today)",
        "[박백엔] 롤백 스크립트 테스트 서버에서 검증 (Due: Tomorrow)",
        "[최QA] 목요일 23시 모니터링 당직표 작성"
    ]
};
