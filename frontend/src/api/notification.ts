import { client } from './client';

// 백엔드 NotificationResponse DTO
export interface NotificationDto {
    id: number;
    type: string;  // PROPOSAL | FRIEND_REQ | TEAM_INVITE | MEETING_INVITE | MEETING_START | MENTION | REOPEN
    title: string;
    body: string;
    isRead: boolean;
    refType: string | null;  // TEAM | MEETING | ISSUE | BRANCH | PROPOSAL | USER
    refId: number | null;
    refDetailId: number | null;
    teamId: number | null;
    createdAt: string;
}

// 읽음 처리 응답
export interface NotificationReadResponse {
    id: number;
    isRead: boolean;
    readAt: string;
}

// 알림 목록 조회
export const getNotifications = async (limit: number = 20): Promise<NotificationDto[]> => {
    const response = await client.get(`/notifications`, { params: { limit } }) as any;
    // API returns { success, data: { notifications: [...] } }
    if (response?.data?.notifications) {
        return response.data.notifications;
    }
    // Fallback
    if (Array.isArray(response?.data)) {
        return response.data;
    }
    return [];
};

// 알림 읽음 처리
export const markNotificationAsRead = async (notificationId: number): Promise<NotificationReadResponse> => {
    const response = await client.put(`/notifications/${notificationId}/read`) as any;
    return response.data;
};

// 알림 삭제
export const deleteNotification = async (notificationId: number): Promise<void> => {
    await client.delete(`/notifications/${notificationId}`);
};

// 전체 읽음 처리
export const markAllNotificationsAsRead = async (): Promise<{ message: string; count: number }> => {
    const response = await client.put('/notifications/read-all') as any;
    return response.data;
};

// 전체 알림 삭제
export const deleteAllNotifications = async (): Promise<{ message: string; count: number }> => {
    const response = await client.delete('/notifications') as any;
    return response.data;
};

// 미읽음 알림 수 조회
export const getUnreadNotificationCount = async (): Promise<number> => {
    const response = await client.get('/notifications/unread-count') as any;
    return response.data?.count ?? 0;
};
