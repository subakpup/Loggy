import { useWebSocketSubscription } from './useWebSocketSubscription';

export interface UserStatusEvent {
    userId: number;
    status: 'ONLINE' | 'OFFLINE' | 'MEETING' | 'EMPTY';
    displayName?: string;
}

/**
 * 사용자 상태 변경 실시간 수신을 위한 WebSocket 훅
 * @param onStatusChange - 상태 변경 시 콜백
 */
export const useUserStatus = (
    onStatusChange: (event: UserStatusEvent) => void
) => {
    useWebSocketSubscription<UserStatusEvent>({
        topic: '/sub/users/status',
        onMessage: onStatusChange,
        debugLabel: 'UserStatus',
    });
};
