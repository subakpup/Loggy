import { useEffect, useRef } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

interface BranchEventMessage {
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
    const clientRef = useRef<Client | null>(null);

    useEffect(() => {
        if (!issueId) return;

        const token = localStorage.getItem('accessToken');
        const client = new Client({
            webSocketFactory: () => new SockJS('/ws'),
            connectHeaders: {
                ...(token ? { Authorization: `Bearer ${token}` } : {}),
            },
            reconnectDelay: 5000,
            heartbeatIncoming: 4000,
            heartbeatOutgoing: 4000,
        });

        client.onConnect = () => {
            console.log('[IssueEvents] WebSocket Connected');

            // Subscribe to issue branch events
            const topic = `/sub/issues/${issueId}/branches`;
            client.subscribe(topic, (message) => {
                if (message.body) {
                    try {
                        const event: BranchEventMessage = JSON.parse(message.body);
                        console.log('[IssueEvents] Received:', event.eventType);
                        onBranchChange(event);
                    } catch (e) {
                        console.error('[IssueEvents] Parse error:', e);
                    }
                }
            });
        };

        client.onStompError = (frame) => {
            console.error('[IssueEvents] STOMP error:', frame.headers['message']);
        };

        client.onDisconnect = () => {
            console.log('[IssueEvents] WebSocket Disconnected');
        };

        client.activate();
        clientRef.current = client;

        return () => {
            if (client.active) {
                client.deactivate();
            }
        };
    }, [issueId, onBranchChange]);
};
