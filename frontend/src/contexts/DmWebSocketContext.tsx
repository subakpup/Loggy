import React, { createContext, useContext, useEffect, useRef, useState, useCallback } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { useAuth } from './AuthContext';
import type { DmMessageDto } from '../api/dm';

interface DmWebSocketContextType {
    isConnected: boolean;
    addMessageListener: (callback: (msg: DmMessageDto) => void) => () => void;
    sendMessage: (sessionId: number, content: string) => void;
}

const DmWebSocketContext = createContext<DmWebSocketContextType | null>(null);

export const useDmWebSocketContext = () => {
    const context = useContext(DmWebSocketContext);
    if (!context) {
        throw new Error('useDmWebSocketContext must be used within DmWebSocketProvider');
    }
    return context;
};

interface DmWebSocketProviderProps {
    children: React.ReactNode;
}

export const DmWebSocketProvider: React.FC<DmWebSocketProviderProps> = ({ children }) => {
    const { user } = useAuth();
    const clientRef = useRef<Client | null>(null);
    const [isConnected, setIsConnected] = useState(false);
    const listenersRef = useRef<Set<(msg: DmMessageDto) => void>>(new Set());

    // Connect when user is available
    useEffect(() => {
        if (!user?.id) {
            // No user, disconnect if connected
            if (clientRef.current?.active) {
                clientRef.current.deactivate();
                clientRef.current = null;
                setIsConnected(false);
            }
            return;
        }

        // Already connected
        if (clientRef.current?.active) return;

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
            console.log('[DmWebSocketContext] Connected');
            setIsConnected(true);

            // Subscribe to user-specific DM topic
            const topic = `/sub/dm/${user.id}`;
            client.subscribe(topic, (message) => {
                if (message.body) {
                    try {
                        const dmMessage: DmMessageDto = JSON.parse(message.body);
                        console.log('[DmWebSocketContext] Received:', dmMessage.id);
                        // Notify all listeners
                        listenersRef.current.forEach(listener => listener(dmMessage));
                    } catch (e) {
                        console.error('[DmWebSocketContext] Parse error:', e);
                    }
                }
            });
        };

        client.onStompError = (frame) => {
            console.error('[DmWebSocketContext] STOMP error:', frame.headers['message']);
        };

        client.onDisconnect = () => {
            console.log('[DmWebSocketContext] Disconnected');
            setIsConnected(false);
        };

        client.activate();
        clientRef.current = client;

        return () => {
            if (client.active) {
                client.deactivate();
            }
        };
    }, [user?.id]);

    // Add message listener (returns unsubscribe function)
    const addMessageListener = useCallback((callback: (msg: DmMessageDto) => void) => {
        listenersRef.current.add(callback);
        return () => {
            listenersRef.current.delete(callback);
        };
    }, []);

    // Send DM message
    const sendMessage = useCallback((sessionId: number, content: string) => {
        if (clientRef.current?.connected) {
            const token = localStorage.getItem('accessToken');
            clientRef.current.publish({
                destination: '/pub/dm.send',
                body: JSON.stringify({ sessionId, content }),
                headers: {
                    ...(token ? { Authorization: `Bearer ${token}` } : {}),
                },
            });
        } else {
            console.warn('[DmWebSocketContext] Not connected');
        }
    }, []);

    return (
        <DmWebSocketContext.Provider value={{ isConnected, addMessageListener, sendMessage }}>
            {children}
        </DmWebSocketContext.Provider>
    );
};
