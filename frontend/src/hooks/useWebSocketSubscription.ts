import { useEffect, useRef } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

export interface WebSocketConfig<T> {
    topic: string;
    onMessage: (data: T) => void;
    onConnect?: () => void;
    onDisconnect?: () => void;
    onError?: (error: string) => void;
    enabled?: boolean;
    debugLabel?: string;
}

/**
 * 공통 WebSocket 구독 훅
 * 각 도메인별 WebSocket 훅에서 재사용
 */
export const useWebSocketSubscription = <T>({
    topic,
    onMessage,
    onConnect,
    onDisconnect,
    onError,
    enabled = true,
    debugLabel = 'WebSocket',
}: WebSocketConfig<T>) => {
    const clientRef = useRef<Client | null>(null);
    const onMessageRef = useRef(onMessage);

    // Keep callback ref updated
    useEffect(() => {
        onMessageRef.current = onMessage;
    }, [onMessage]);

    useEffect(() => {
        if (!enabled || !topic) return;

        const token = localStorage.getItem('accessToken');
        const client = new Client({
            webSocketFactory: () => new SockJS('/ws'),
            connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
            reconnectDelay: 5000,
            heartbeatIncoming: 4000,
            heartbeatOutgoing: 4000,
        });

        client.onConnect = () => {
            console.log(`[${debugLabel}] WebSocket Connected`);
            onConnect?.();

            client.subscribe(topic, (message) => {
                if (message.body) {
                    try {
                        const data = JSON.parse(message.body) as T;
                        console.log(`[${debugLabel}] Received:`, data);
                        onMessageRef.current(data);
                    } catch (e) {
                        console.error(`[${debugLabel}] Parse error:`, e);
                    }
                }
            });
        };

        client.onStompError = (frame) => {
            const errorMessage = frame.headers['message'] || 'Unknown error';
            console.error(`[${debugLabel}] STOMP error:`, errorMessage);
            onError?.(errorMessage);
        };

        client.onDisconnect = () => {
            console.log(`[${debugLabel}] WebSocket Disconnected`);
            onDisconnect?.();
        };

        client.activate();
        clientRef.current = client;

        return () => {
            if (client.active) {
                client.deactivate();
            }
        };
    }, [topic, enabled, debugLabel]);

    return clientRef;
};
