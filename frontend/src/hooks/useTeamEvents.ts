import { useWebSocketSubscription } from './useWebSocketSubscription';

export interface TeamEvent {
    eventType: 'MEMBER_JOINED' | 'MEMBER_KICKED' | 'TEAM_DELETED' | 'MEETING_CREATED';
    teamId: number;
    teamName: string;
    userId: number;
    userName: string;
}

/**
 * 팀 이벤트 실시간 수신을 위한 WebSocket 훅
 * @param userId - 현재 사용자 ID
 * @param onEvent - 팀 이벤트 수신 시 콜백
 */
export const useTeamEvents = (
    userId: number | undefined,
    onEvent: (event: TeamEvent) => void
) => {
    useWebSocketSubscription<TeamEvent>({
        topic: `/sub/users/${userId}/teams`,
        onMessage: onEvent,
        enabled: !!userId,
        debugLabel: 'TeamEvents',
    });
};
