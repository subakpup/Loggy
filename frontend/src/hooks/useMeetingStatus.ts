import { useWebSocketSubscription } from './useWebSocketSubscription';

export interface MeetingStatusEvent {
    eventType: 'STARTED' | 'ENDED';
    meetingId: number;
    status: string;
    startedAt?: string;
    finishedAt?: string;
}

/**
 * 회의 상태 변경 실시간 수신을 위한 WebSocket 훅
 * @param meetingId - 회의 ID
 * @param onStatusChange - 상태 변경 시 콜백
 */
export const useMeetingStatus = (
    meetingId: number | undefined,
    onStatusChange: (event: MeetingStatusEvent) => void
) => {
    useWebSocketSubscription<MeetingStatusEvent>({
        topic: `/sub/meetings/${meetingId}/status`,
        onMessage: onStatusChange,
        enabled: !!meetingId,
        debugLabel: 'MeetingStatus',
    });
};
