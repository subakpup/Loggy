import { useEffect, useRef } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

interface IssueEventMessage {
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
    const clientRef = useRef<Client | null>(null);

    useEffect(() => {
        if (!meetingId) return;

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
            console.log('[MeetingEvents] WebSocket Connected');

            // Subscribe to meeting issue events
            const topic = `/sub/meetings/${meetingId}/issues`;
            client.subscribe(topic, (message) => {
                if (message.body) {
                    try {
                        const event: IssueEventMessage = JSON.parse(message.body);
                        console.log('[MeetingEvents] Received:', event.eventType);
                        onIssueChange(event);
                    } catch (e) {
                        console.error('[MeetingEvents] Parse error:', e);
                    }
                }
            });
        };

        client.onStompError = (frame) => {
            console.error('[MeetingEvents] STOMP error:', frame.headers['message']);
        };

        client.onDisconnect = () => {
            console.log('[MeetingEvents] WebSocket Disconnected');
        };

        client.activate();
        clientRef.current = client;

        return () => {
            if (client.active) {
                client.deactivate();
            }
        };
    }, [meetingId, onIssueChange]);
};
