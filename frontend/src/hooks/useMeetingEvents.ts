import { useWebSocketSubscription } from './useWebSocketSubscription';

export interface IssueEventMessage {
    eventType: 'CREATED' | 'SUB_CREATED' | 'UPDATED' | 'DELETED';
    data: unknown;
}

/**
 * Hook to subscribe to meeting-level events (issue CRUD)
 * @param meetingId - The meeting ID to subscribe to
 * @param onIssueChange - Callback when any issue event is received
 */
export const useMeetingEvents = (
    meetingId: number,
    onIssueChange: (event: IssueEventMessage) => void
) => {
    useWebSocketSubscription<IssueEventMessage>({
        topic: `/sub/meetings/${meetingId}/issues`,
        onMessage: onIssueChange,
        enabled: !!meetingId,
        debugLabel: 'MeetingEvents',
    });
};
