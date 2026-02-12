import { createContext, useContext, useState, useEffect, useCallback, type ReactNode } from 'react';
import { useAuth } from './AuthContext';
import { useNotifications } from '../hooks/useNotifications';
import {
    getNotifications,
    markNotificationAsRead,
    deleteNotification,
    markAllNotificationsAsRead,
    deleteAllNotifications,
    type NotificationDto
} from '../api/notification';
import { getReceivedInvites, respondToInvite } from '../api/team';
import type { Notification, NotiType } from '../types';

// ID offset to distinguish team invites from regular notifications
// Regular notification IDs are < INVITE_ID_OFFSET, invite IDs are >= INVITE_ID_OFFSET
const INVITE_ID_OFFSET = 100000;

interface NotificationContextType {
    notifications: Notification[];
    unreadCount: number;
    loading: boolean;
    markAsRead: (id: number) => Promise<void>;
    deleteNoti: (id: number) => Promise<void>;
    markAllRead: () => Promise<void>;
    deleteAll: () => Promise<void>;
    acceptInvite: (notificationId: number) => Promise<void>;
    rejectInvite: (notificationId: number) => Promise<void>;
    refreshNotifications: () => Promise<void>;
    getNotificationLink: (noti: Notification) => string | null;
}

const NotificationContext = createContext<NotificationContextType | undefined>(undefined);

// Helper to map backend types
const mapNotificationType = (backendType: string): NotiType => {
    const typeMap: Record<string, NotiType> = {
        'PROPOSAL': 'PR',
        'FRIEND_REQ': 'FRIEND_REQ',
        'TEAM_INVITE': 'TEAM_INVITE',
        'MEETING_INVITE': 'MEETING_INVITE',
        'MEETING_START': 'MEETING_START',
        'MENTION': 'MENTION',
        'REOPEN': 'ISSUE_REOPEN',
    };
    return typeMap[backendType] || 'MENTION';
};

// Helper for relative time
const formatRelativeTime = (dateString: string): string => {
    const date = new Date(dateString);
    const now = new Date();
    const diffMs = now.getTime() - date.getTime();
    const diffMins = Math.floor(diffMs / 60000);
    const diffHours = Math.floor(diffMins / 60);
    const diffDays = Math.floor(diffHours / 24);

    if (diffMins < 1) return 'Now';
    if (diffMins < 60) return `${diffMins}m ago`;
    if (diffHours < 24) return `${diffHours}h ago`;
    return `${diffDays}d ago`;
};

export const NotificationProvider = ({ children }: { children: ReactNode }) => {
    const { user } = useAuth();
    const [notifications, setNotifications] = useState<Notification[]>([]);
    const [loading, setLoading] = useState(true);

    // Fetch Notifications & Invites
    const refreshNotifications = useCallback(async () => {
        if (!user) return;

        try {
            // 1. Fetch Invites
            let inviteNotifications: Notification[] = [];
            try {
                const invites = await getReceivedInvites();
                inviteNotifications = invites
                    .filter(inv => inv.status === 'PENDING')
                    .map(inv => ({
                        id: inv.id + INVITE_ID_OFFSET, // Offset for invites
                        type: 'TEAM_INVITE' as NotiType,
                        content: `'${inv.teamName}' 팀에서 초대가 도착했습니다. (from ${inv.inviterName})`,
                        time: formatRelativeTime(inv.createdAt),
                        read: false,
                        teamId: inv.teamId,
                        refId: inv.teamId,
                        refDetailId: inv.id
                    }));
            } catch (e) {
                console.error("Failed to load invites", e);
            }

            // 2. Fetch Notifications
            let uiNotifications: Notification[] = [];
            try {
                const notificationsData = await getNotifications(20);
                uiNotifications = notificationsData
                    .filter((n: NotificationDto) => n.type !== 'TEAM_INVITE') // Prevent duplicates if backend sends invites as notis too
                    .map((n: NotificationDto) => ({
                        id: n.id,
                        type: mapNotificationType(n.type),
                        content: n.body || n.title,
                        time: formatRelativeTime(n.createdAt),
                        read: n.isRead,
                        teamId: n.teamId,
                        refId: n.refId,
                        refDetailId: n.refDetailId
                    }));
            } catch (e) {
                console.error("Failed to load notifications", e);
            }

            // Merge
            // Sort by time roughly (invites don't have exact same timestamp format but we can assume 'Now' or parse)
            // For now just spread invites first or last? Invites are important, put them first?
            // Actually invites are usually "older" than "Now", but let's put them.
            // A better merge would be to sort by ID or time, but time strings are fuzzy.
            // Let's just concat invites + notifications
            setNotifications([...inviteNotifications, ...uiNotifications]);
        } catch (error) {
            console.error("Error refreshing notifications:", error);
        } finally {
            setLoading(false);
        }
    }, [user]);

    // Initial Load
    useEffect(() => {
        if (user) {
            refreshNotifications();
        } else {
            setNotifications([]);
        }
    }, [user, refreshNotifications]);

    // Real-time Handler
    const handleNewNotification = useCallback((notification: NotificationDto) => {
        // If it's a team invite, we should refresh to get the full invite details (id, team name etc)
        if (notification.type === 'TEAM_INVITE') {
            refreshNotifications();

            // Show browser notification if possible or just rely on the badge
            if (Notification.permission === 'granted') {
                new Notification('New Team Invite', { body: notification.body });
            }
            return;
        }

        const newNoti: Notification = {
            id: notification.id,
            type: mapNotificationType(notification.type),
            content: notification.body || notification.title,
            time: formatRelativeTime(notification.createdAt),
            read: notification.isRead,
            teamId: notification.teamId,
            refId: notification.refId,
            refDetailId: notification.refDetailId
        };

        setNotifications(prev => [newNoti, ...prev]);

        // Simple browser notification request
        if (Notification.permission === 'granted') {
            new Notification(newNoti.type, { body: newNoti.content });
        }
    }, [refreshNotifications]);

    // Request Browser Notification Permission
    useEffect(() => {
        if (Notification.permission !== 'granted' && Notification.permission !== 'denied') {
            Notification.requestPermission();
        }
    }, []);

    useNotifications(user?.id, handleNewNotification);

    // Actions
    const markAsRead = async (id: number) => {
        // Optimistic
        setNotifications(prev => prev.map(n => n.id === id ? { ...n, read: true } : n));
        if (id < INVITE_ID_OFFSET) {
            await markNotificationAsRead(id);
        }
    };

    const deleteNoti = async (id: number) => {
        // Optimistic
        setNotifications(prev => prev.filter(n => n.id !== id));
        if (id < INVITE_ID_OFFSET) {
            await deleteNotification(id);
        }
    };

    const markAllRead = async () => {
        setNotifications(prev => prev.map(n => ({ ...n, read: true })));
        await markAllNotificationsAsRead();
    };

    const deleteAll = async () => {
        setNotifications(prev => prev.filter(n => n.id >= INVITE_ID_OFFSET)); // Keep invites
        await deleteAllNotifications();
    };

    const acceptInvite = async (notificationId: number) => {
        const inviteId = notificationId - INVITE_ID_OFFSET;
        await respondToInvite(inviteId, true);
        setNotifications(prev => prev.filter(n => n.id !== notificationId));
    };

    const rejectInvite = async (notificationId: number) => {
        const inviteId = notificationId - INVITE_ID_OFFSET;
        await respondToInvite(inviteId, false);
        setNotifications(prev => prev.filter(n => n.id !== notificationId));
    };

    // 딥링크 경로 생성
    const getNotificationLink = useCallback((noti: Notification): string | null => {
        switch (noti.type) {
            case 'TEAM_INVITE':
                return noti.teamId ? `/team/${noti.teamId}` : null;
            case 'MEETING_INVITE':
            case 'MEETING_START':
                return noti.teamId && noti.refId
                    ? `/team/${noti.teamId}/meeting/${noti.refId}` : null;
            case 'PR':
            case 'MENTION':
            case 'ISSUE_REOPEN':
                return noti.teamId && noti.refId && noti.refDetailId
                    ? `/team/${noti.teamId}/meeting/${noti.refId}/issue/${noti.refDetailId}` : null;
            case 'FRIEND_REQ':
            default:
                return null;
        }
    }, []);

    const unreadCount = notifications.filter(n => !n.read).length;

    return (
        <NotificationContext.Provider value={{
            notifications,
            unreadCount,
            loading,
            markAsRead,
            deleteNoti,
            markAllRead,
            deleteAll,
            acceptInvite,
            rejectInvite,
            refreshNotifications,
            getNotificationLink
        }}>
            {children}
        </NotificationContext.Provider>
    );
};

export const useNotificationContext = () => {
    const context = useContext(NotificationContext);
    if (!context) {
        throw new Error('useNotificationContext must be used within a NotificationProvider');
    }
    return context;
};
