import { useWebSocketSubscription } from './useWebSocketSubscription';

export interface IssueStatusEventMessage {
    eventType: 'STATUS_CHANGED';
    data: {
        issueId: number;
        status: 'OPEN' | 'IN_REVIEW' | 'CLOSED';
    };
}

export const useIssueStatusEvents = (
    issueId: number,
    onStatusChange: (event: IssueStatusEventMessage) => void
) => {
    useWebSocketSubscription<IssueStatusEventMessage>({
        topic: `/sub/issues/${issueId}/status`,
        onMessage: onStatusChange,
        enabled: !!issueId,
        debugLabel: 'IssueStatusEvents',
    });
};
