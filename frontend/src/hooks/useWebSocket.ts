import { useEffect, useState, useCallback, useRef } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

interface ChatMessageDto {
    scopeType: 'MEETING' | 'ISSUE' | 'BRANCH';
    scopeId: number;
    userId: number;
    content: string;
    chatType?: 'COMMIT' | 'SYSTEM' | null;
    refChatId?: number;
    seq?: number;
    sendAt?: string;
}

export const useWebSocket = (scopeType: 'MEETING' | 'ISSUE' | 'BRANCH', scopeId: number) => {
    const [messages, setMessages] = useState<ChatMessageDto[]>([]);
    const [status, setStatus] = useState<'CONNECTING' | 'CONNECTED' | 'DISCONNECTED'>('DISCONNECTED');
    const clientRef = useRef<Client | null>(null);

    // Initial connection and subscription
    useEffect(() => {
        if (!scopeId) return;

        // Create Client
        const client = new Client({
            webSocketFactory: () => new SockJS('/api/v1/ws'), // Proxy path
            // debug: (str) => console.log(str),
            reconnectDelay: 5000,
            heartbeatIncoming: 4000,
            heartbeatOutgoing: 4000,
        });

        client.onConnect = () => {
            setStatus('CONNECTED');
            console.log('WebSocket Connected');

            // Subscribe to channel
            const topic = `/sub/chats/${scopeType.toLowerCase()}/${scopeId}`;
            client.subscribe(topic, (message) => {
                if (message.body) {
                    const receivedMsg: ChatMessageDto = JSON.parse(message.body);
                    setMessages((prev) => [...prev, receivedMsg]);
                }
            });
        };

        client.onStompError = (frame) => {
            console.error('Broker reported error: ' + frame.headers['message']);
            console.error('Additional details: ' + frame.body);
            setStatus('DISCONNECTED');
        };

        client.onDisconnect = () => {
            setStatus('DISCONNECTED');
            console.log('WebSocket Disconnected');
        };

        client.activate();
        clientRef.current = client;
        setStatus('CONNECTING');

        return () => {
            if (client.active) {
                client.deactivate();
            }
        };
    }, [scopeType, scopeId]);

    // Send Message Function
    const sendMessage = useCallback((content: string, userId: number, type: 'COMMIT' | 'SYSTEM' | null = null) => {
        if (clientRef.current && clientRef.current.connected) {
            const payload: ChatMessageDto = {
                scopeType,
                scopeId,
                userId,
                content,
                chatType: type,
            };
            clientRef.current.publish({
                destination: '/pub/chats/message',
                body: JSON.stringify(payload),
            });
        } else {
            console.warn('WebSocket is not connected');
        }
    }, [scopeType, scopeId]);

    // Clear messages (optional, for channel switching)
    const clearMessages = () => setMessages([]);

    return { messages, sendMessage, status, clearMessages };
};
