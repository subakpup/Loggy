import { createContext, useContext, useState, useEffect, useCallback, useRef, type ReactNode } from 'react';
import { useAuth } from './AuthContext';
import { useDmWebSocket } from '../hooks/useDmWebSocket';
import {
    getDmSessions,
    markDmAsRead,
    type DmSessionDto,
    type DmMessageDto
} from '../api/dm';

interface DmSessionContextType {
    sessions: DmSessionDto[];
    loadingSessions: boolean;
    totalUnread: number;
    refreshSessions: () => Promise<void>;
    markSessionAsRead: (sessionId: number) => Promise<void>;
    updateSessionFromMessage: (message: DmMessageDto) => void;
    sendMessage: (sessionId: number, content: string) => void;
    subscribeToMessages: (callback: (message: DmMessageDto) => void) => () => void;
}

const DmSessionContext = createContext<DmSessionContextType | undefined>(undefined);

export const useDmSessionContext = () => {
    const context = useContext(DmSessionContext);
    if (!context) {
        throw new Error('useDmSessionContext must be used within a DmSessionProvider');
    }
    return context;
};

interface DmSessionProviderProps {
    children: ReactNode;
}

export const DmSessionProvider = ({ children }: DmSessionProviderProps) => {
    const { user } = useAuth();
    const [sessions, setSessions] = useState<DmSessionDto[]>([]);
    const [loadingSessions, setLoadingSessions] = useState(false);

    // Message subscribers (for popup and other components to receive real-time messages)
    const messageSubscribers = useRef<Set<(message: DmMessageDto) => void>>(new Set());

    // Subscribe to messages
    const subscribeToMessages = useCallback((callback: (message: DmMessageDto) => void) => {
        messageSubscribers.current.add(callback);
        return () => {
            messageSubscribers.current.delete(callback);
        };
    }, []);

    // Calculate total unread
    const totalUnread = sessions.reduce((sum, s) => sum + s.unreadCount, 0);

    // Load sessions
    const refreshSessions = useCallback(async () => {
        if (!user) return;
        setLoadingSessions(true);
        try {
            const list = await getDmSessions();
            setSessions(list);
        } catch (error) {
            console.error('[DmSessionContext] Failed to load sessions:', error);
        } finally {
            setLoadingSessions(false);
        }
    }, [user]);

    // Initial load
    useEffect(() => {
        if (user) {
            refreshSessions();
        }
    }, [user, refreshSessions]);

    // Mark session as read (updates local state immediately)
    const markSessionAsRead = useCallback(async (sessionId: number) => {
        // Optimistic update
        setSessions(prev => prev.map(s =>
            s.sessionId === sessionId ? { ...s, unreadCount: 0 } : s
        ));
        try {
            await markDmAsRead(sessionId);
        } catch (error) {
            console.error('[DmSessionContext] Failed to mark as read:', error);
            // Could revert optimistic update here if needed
        }
    }, []);

    // Update session from new message
    const updateSessionFromMessage = useCallback((message: DmMessageDto) => {
        setSessions(prev => {
            const idx = prev.findIndex(s => s.sessionId === message.sessionId);
            if (idx >= 0) {
                const updated = [...prev];
                updated[idx] = {
                    ...updated[idx],
                    lastMessage: message.content,
                    lastMessageAt: message.sendAt,
                    // Note: unreadCount increment is handled by the caller based on context
                };
                // Re-sort by lastMessageAt
                return updated.sort((a, b) =>
                    new Date(b.lastMessageAt || 0).getTime() - new Date(a.lastMessageAt || 0).getTime()
                );
            }
            // New session - trigger full refresh
            refreshSessions();
            return prev;
        });
    }, [refreshSessions]);

    // Increment unread for a session (called when message comes from others)
    const incrementUnread = useCallback((sessionId: number) => {
        setSessions(prev => prev.map(s =>
            s.sessionId === sessionId ? { ...s, unreadCount: s.unreadCount + 1 } : s
        ));
    }, []);

    // Handle incoming WebSocket messages
    const handleNewMessage = useCallback((message: DmMessageDto) => {
        // Update session list
        updateSessionFromMessage(message);

        // If message is from someone else, increment unread
        // The component using this context will handle its own read logic
        if (message.senderId !== user?.id) {
            incrementUnread(message.sessionId);
        }

        // Notify all subscribers (popup, page, etc.)
        messageSubscribers.current.forEach(callback => callback(message));
    }, [user?.id, updateSessionFromMessage, incrementUnread]);

    const { sendDmMessage } = useDmWebSocket(user?.id, handleNewMessage);

    // Wrap sendMessage
    const sendMessage = useCallback((sessionId: number, content: string) => {
        sendDmMessage(sessionId, content);
    }, [sendDmMessage]);

    return (
        <DmSessionContext.Provider value={{
            sessions,
            loadingSessions,
            totalUnread,
            refreshSessions,
            markSessionAsRead,
            updateSessionFromMessage,
            sendMessage,
            subscribeToMessages
        }}>
            {children}
        </DmSessionContext.Provider>
    );
};
