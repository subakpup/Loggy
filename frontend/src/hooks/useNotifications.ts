import { useEffect, useRef } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import type { NotificationDto } from '../api/notification';

/**
 * Hook to subscribe to real-time notifications via WebSocket
 * @param userId - The current user's ID
 * @param onNotification - Callback when a new notification is received
 */
export const useNotifications = (
    userId: number | undefined,
    onNotification: (notification: NotificationDto) => void
) => {
    const clientRef = useRef<Client | null>(null);
    const onNotificationRef = useRef(onNotification);

    // Keep callback ref updated
    useEffect(() => {
        onNotificationRef.current = onNotification;
    }, [onNotification]);

    useEffect(() => {
        if (!userId) return;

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
            console.log('[Notifications] WebSocket Connected');

            // Subscribe to user-specific notification topic
            const topic = `/sub/notifications/${userId}`;
            client.subscribe(topic, (message) => {
                if (message.body) {
                    try {
                        const notification: NotificationDto = JSON.parse(message.body);
                        console.log('[Notifications] Received:', notification.type);
                        onNotificationRef.current(notification);
                    } catch (e) {
                        console.error('[Notifications] Parse error:', e);
                    }
                }
            });
        };

        client.onStompError = (frame) => {
            console.error('[Notifications] STOMP error:', frame.headers['message']);
        };

        client.onDisconnect = () => {
            console.log('[Notifications] WebSocket Disconnected');
        };

        client.activate();
        clientRef.current = client;

        return () => {
            if (client.active) {
                client.deactivate();
            }
        };
    }, [userId]);
};
