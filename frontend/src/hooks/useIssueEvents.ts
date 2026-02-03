import { useWebSocketSubscription } from './useWebSocketSubscription';

export interface BranchEventMessage {
    eventType: 'CREATED' | 'UPDATED' | 'DELETED';
    data: unknown;
}

/**
 * Hook to subscribe to issue-level branch events
 * @param issueId - The issue ID to subscribe to
 * @param onBranchChange - Callback when any branch event is received
 */
export const useIssueEvents = (
    issueId: number,
    onBranchChange: (event: BranchEventMessage) => void
) => {
    useWebSocketSubscription<BranchEventMessage>({
        topic: `/sub/issues/${issueId}/branches`,
        onMessage: onBranchChange,
        enabled: !!issueId,
        debugLabel: 'IssueEvents',
    });
};
